package io.github.jlassiraed.gdpr.core.subject.application;

import io.github.jlassiraed.gdpr.core.shared.Fields;
import io.github.jlassiraed.gdpr.core.subject.domain.BelongsToSubject;
import io.github.jlassiraed.gdpr.core.subject.domain.DataSubjectId;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectResolutionException;
import io.github.jlassiraed.gdpr.core.subject.port.out.DataSubjectResolver;
import io.github.jlassiraed.gdpr.core.subject.port.out.ReferenceAccess;
import java.lang.reflect.Field;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * Reads the owner from {@link DataSubjectId}, following {@link BelongsToSubject} references.
 */
public final class AnnotationDataSubjectResolver implements DataSubjectResolver {

    private final ReferenceAccess references;

    public AnnotationDataSubjectResolver() {
        this((reference, field) -> Fields.read(field, reference));
    }

    public AnnotationDataSubjectResolver(ReferenceAccess references) {
        this.references = Objects.requireNonNull(references);
    }

    @Override
    public Optional<SubjectId> resolve(Object entity) {
        Set<Object> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        Object current = entity;
        while (current != null && visited.add(current)) {
            Optional<DataSubjectId> declaration = declarationOn(current.getClass());
            if (declaration.isPresent()) {
                return subjectOf(current, declaration.get());
            }
            current = ownerOf(current);
        }
        return Optional.empty();
    }

    private static Optional<DataSubjectId> declarationOn(Class<?> type) {
        return Stream.<Class<?>>iterate(type, Objects::nonNull, Class::getSuperclass)
                .map(declaring -> declaring.getAnnotation(DataSubjectId.class))
                .filter(Objects::nonNull)
                .findFirst();
    }

    private Object ownerOf(Object entity) {
        List<Field> owners = Fields.of(entity.getClass())
                .filter(field -> field.isAnnotationPresent(BelongsToSubject.class))
                .toList();
        if (owners.size() > 1) {
            throw new SubjectResolutionException(
                    "Several @BelongsToSubject fields in " + entity.getClass().getName());
        }
        return owners.isEmpty() ? null : references.read(entity, owners.getFirst());
    }

    private Optional<SubjectId> subjectOf(Object entity, DataSubjectId declaration) {
        Optional<SubjectId> subject = textOf(entity, declaration.value()).map(SubjectId::of);
        if (declaration.tenant().isEmpty()) {
            return subject;
        }
        // A declared but empty tenant must never fall back to the default one.
        Optional<String> tenant = textOf(entity, declaration.tenant());
        return subject.flatMap(owner -> tenant.map(owner::inTenant));
    }

    private Optional<String> textOf(Object entity, String fieldName) {
        Field field = Fields.of(entity.getClass())
                .filter(candidate -> candidate.getName().equals(fieldName))
                .findFirst()
                .orElseThrow(() -> new SubjectResolutionException(
                        "@DataSubjectId names a missing field in " + entity.getClass().getName()));
        Object value = references.read(entity, field);
        // Other types may have no stable text form, which would silently change the owner.
        if (value != null
                && !(value instanceof String || value instanceof Number || value instanceof UUID)) {
            throw new SubjectResolutionException(
                    "A subject identifier or tenant must be a String, a number or a UUID: " + fieldName);
        }
        return Optional.ofNullable(value)
                .map(Object::toString)
                .filter(text -> !text.isBlank());
    }
}
