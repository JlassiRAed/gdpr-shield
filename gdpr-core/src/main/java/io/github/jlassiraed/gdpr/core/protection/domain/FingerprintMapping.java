package io.github.jlassiraed.gdpr.core.protection.domain;

import java.lang.reflect.Field;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * Where a persisted class holds search fingerprints ({@code indexedIn} fields), and how to find the
 * rows of one owner, as persistence adapters need to remove them on erasure.
 *
 * <p>Paths are dotted field names, such as {@code contact.phoneIndex}.
 */
public record FingerprintMapping(List<String> fingerprintPaths, OwnerMapping owner) {

    /**
     * @param embedded whether a {@code @ProtectNested} field is stored inside the object declaring it
     * @return empty if the class holds no fingerprint
     * @throws InvalidMappingException if it holds some but their owner cannot be found through
     *     {@code @DataSubjectId} and {@code @BelongsToSubject}
     */
    public static Optional<FingerprintMapping> of(Class<?> type, Predicate<Field> embedded) {
        List<String> paths = fingerprintPaths(type, "", embedded, new HashSet<>()).toList();
        return paths.isEmpty()
                ? Optional.empty()
                : Optional.of(new FingerprintMapping(paths, OwnerMapping.of(type)));
    }

    private static Stream<String> fingerprintPaths(
            Class<?> type, String prefix, Predicate<Field> embedded, Set<Class<?>> enclosing) {
        if (!enclosing.add(type)) {
            return Stream.empty();
        }
        List<String> paths = OwnerMapping.fieldsOf(type)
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
}
