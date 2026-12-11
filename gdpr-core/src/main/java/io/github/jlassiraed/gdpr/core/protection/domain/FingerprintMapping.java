package io.github.jlassiraed.gdpr.core.protection.domain;

import io.github.jlassiraed.gdpr.core.subject.domain.BelongsToSubject;
import io.github.jlassiraed.gdpr.core.subject.domain.DataSubjectId;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * Where a persisted class holds search fingerprints ({@code indexedIn} fields), and how to find the
 * rows of one owner, as persistence adapters need to remove them on erasure.
 *
 * <p>Paths are dotted field names, such as {@code customer.id}.
 */
public final class FingerprintMapping {

    private record Property(String path, Class<?> type) {}

    private final List<String> fingerprintPaths;
    private final Property id;
    private final Optional<Property> tenant;

    private FingerprintMapping(List<String> fingerprintPaths, Property id, Optional<Property> tenant) {
        this.fingerprintPaths = fingerprintPaths;
        this.id = id;
        this.tenant = tenant;
    }

    /**
     * @param embedded whether a {@code @ProtectNested} field is stored inside the object declaring it
     * @return empty if the class holds no fingerprint
     * @throws InvalidMappingException if it holds some but their owner cannot be found through
     *     {@code @DataSubjectId} and {@code @BelongsToSubject}
     */
    public static Optional<FingerprintMapping> of(Class<?> type, Predicate<Field> embedded) {
        List<String> paths = fingerprintPaths(type, "", embedded, new HashSet<>()).toList();
        return paths.isEmpty() ? Optional.empty() : Optional.of(ownedBy(type, "", paths, new HashSet<>()));
    }

    /** Whether the owner fields belong to another object than the one holding the fingerprints. */
    public boolean isOwnedThroughReference() {
        return id.path().contains(".");
    }

    public List<String> fingerprintPaths() {
        return fingerprintPaths;
    }

    /**
     * The values the owner fields of the subject's rows have, by path. Empty if the subject cannot
     * own any row, for instance because its identifier does not have the right form.
     */
    public Optional<Map<String, Object>> criteriaFor(SubjectId subjectId) {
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

    private static Stream<String> fingerprintPaths(
            Class<?> type, String prefix, Predicate<Field> embedded, Set<Class<?>> enclosing) {
        if (!enclosing.add(type)) {
            return Stream.empty();
        }
        List<String> paths = fieldsOf(type)
                .flatMap(field -> {
                    PersonalData personal = field.getAnnotation(PersonalData.class);
                    if (personal != null && !personal.indexedIn().isEmpty()) {
                        return Stream.of(prefix + personal.indexedIn());
                    }
                    if (field.isAnnotationPresent(ProtectNested.class) && embedded.test(field)) {
                        return fingerprintPaths(
                                field.getType(), prefix + field.getName() + ".", embedded, enclosing);
                    }
                    return Stream.empty();
                })
                .toList();
        enclosing.remove(type);
        return paths.stream();
    }

    private static FingerprintMapping ownedBy(
            Class<?> type, String prefix, List<String> paths, Set<Class<?>> visited) {
        Optional<DataSubjectId> declared = Stream.<Class<?>>iterate(type, Objects::nonNull, Class::getSuperclass)
                .map(declaring -> declaring.getAnnotation(DataSubjectId.class))
                .filter(Objects::nonNull)
                .findFirst();
        if (declared.isPresent()) {
            Optional<Property> tenant = Optional.of(declared.get().tenant())
                    .filter(name -> !name.isEmpty())
                    .map(name -> property(type, prefix, name));
            return new FingerprintMapping(paths, property(type, prefix, declared.get().value()), tenant);
        }
        List<Field> references = fieldsOf(type)
                .filter(field -> field.isAnnotationPresent(BelongsToSubject.class))
                .toList();
        if (references.size() != 1 || !visited.add(type)) {
            throw new InvalidMappingException(
                    "Cannot find the owner of the fingerprints held by " + type.getName());
        }
        Field reference = references.getFirst();
        return ownedBy(reference.getType(), prefix + reference.getName() + ".", paths, visited);
    }

    private static Property property(Class<?> type, String prefix, String name) {
        Field field = fieldsOf(type)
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

    private static Stream<Field> fieldsOf(Class<?> type) {
        return Stream.<Class<?>>iterate(type, Objects::nonNull, Class::getSuperclass)
                .flatMap(declaring -> Arrays.stream(declaring.getDeclaredFields()));
    }
}
