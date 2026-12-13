package io.github.jlassiraed.gdpr.core.erasure.application;

import io.github.jlassiraed.gdpr.core.erasure.port.out.SubjectRecordStore;
import io.github.jlassiraed.gdpr.core.protection.domain.InvalidMappingException;
import io.github.jlassiraed.gdpr.core.shared.Fields;
import io.github.jlassiraed.gdpr.core.subject.domain.BelongsToSubject;
import io.github.jlassiraed.gdpr.core.subject.domain.DataSubjectId;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.lang.reflect.Field;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * How to find the records of one owner of a stored class, through {@code @DataSubjectId} and
 * {@code @BelongsToSubject}. Paths are dotted field names, such as {@code customer.id}.
 */
final class OwnerMapping {

    private record Property(String path, Class<?> type) {}

    private final Property id;
    private final Optional<Property> tenant;

    private OwnerMapping(Property id, Optional<Property> tenant) {
        this.id = id;
        this.tenant = tenant;
    }

    /** @throws InvalidMappingException if the annotations do not lead to an owner */
    static OwnerMapping of(Class<?> type) {
        return ownedBy(type, "", new HashSet<>());
    }

    static boolean isDeclaredBy(Class<?> type) {
        return type.isAnnotationPresent(DataSubjectId.class) || references(type).size() == 1;
    }

    /**
     * @throws InvalidMappingException if the owner is reached through a reference that the store
     *     cannot follow in a query
     */
    OwnerMapping reachableBy(SubjectRecordStore store, Class<?> type) {
        boolean throughReference = id.path().contains(".");
        if (throughReference && !store.followsReferences()) {
            throw new InvalidMappingException("Cannot find the owner of the data held by " + type.getName());
        }
        return this;
    }

    /**
     * The values the owner fields of the subject's records have, by path. Empty if the subject cannot
     * own any record, for instance because its identifier does not have the right form.
     */
    Optional<Map<String, Object>> criteriaFor(SubjectId subjectId) {
        // A class without a tenant field only holds data of the default tenant.
        if (tenant.isEmpty() && !subjectId.tenant().equals(SubjectId.DEFAULT_TENANT)) {
            return Optional.empty();
        }
        Map<String, Object> criteria = new LinkedHashMap<>();
        Optional<Object> owner = valueOf(subjectId.value(), id.type());
        owner.ifPresent(value -> criteria.put(id.path(), value));
        Optional<Object> ownerTenant = tenant.flatMap(property -> valueOf(subjectId.tenant(), property.type()));
        ownerTenant.ifPresent(value -> criteria.put(tenant.orElseThrow().path(), value));
        boolean complete = owner.isPresent() && tenant.isPresent() == ownerTenant.isPresent();
        return complete ? Optional.of(criteria) : Optional.empty();
    }

    private static List<Field> references(Class<?> type) {
        return Fields.of(type)
                .filter(field -> field.isAnnotationPresent(BelongsToSubject.class))
                .toList();
    }

    private static OwnerMapping ownedBy(Class<?> type, String prefix, Set<Class<?>> visited) {
        DataSubjectId declared = type.getAnnotation(DataSubjectId.class);
        if (declared != null) {
            Optional<Property> tenant = Optional.of(declared.tenant())
                    .filter(name -> !name.isEmpty())
                    .map(name -> property(type, prefix, name));
            return new OwnerMapping(property(type, prefix, declared.value()), tenant);
        }
        List<Field> references = references(type);
        if (references.size() != 1 || !visited.add(type)) {
            throw new InvalidMappingException("Cannot find the owner of the data held by " + type.getName());
        }
        Field reference = references.getFirst();
        return ownedBy(reference.getType(), prefix + reference.getName() + ".", visited);
    }

    private static Property property(Class<?> type, String prefix, String name) {
        Field field = Fields.of(type)
                .filter(candidate -> candidate.getName().equals(name))
                .findFirst()
                .orElseThrow(() -> new InvalidMappingException("No field " + name + " in " + type.getName()));
        return new Property(prefix + name, field.getType());
    }

    private static Optional<Object> valueOf(String text, Class<?> type) {
        try {
            if (type == String.class) {
                return Optional.of(text);
            }
            if (type == Long.class || type == long.class) {
                return Optional.of(Long.valueOf(text));
            }
            if (type == Integer.class || type == int.class) {
                return Optional.of(Integer.valueOf(text));
            }
            if (type == UUID.class) {
                return Optional.of(UUID.fromString(text));
            }
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
        throw new InvalidMappingException("Unsupported type of owner identifier: " + type.getName());
    }
}
