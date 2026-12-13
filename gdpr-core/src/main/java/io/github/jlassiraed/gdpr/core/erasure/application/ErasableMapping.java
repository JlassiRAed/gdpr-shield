package io.github.jlassiraed.gdpr.core.erasure.application;

import io.github.jlassiraed.gdpr.core.protection.domain.InvalidMappingException;
import io.github.jlassiraed.gdpr.core.protection.domain.PersonalData;
import io.github.jlassiraed.gdpr.core.protection.domain.ProtectNested;
import io.github.jlassiraed.gdpr.core.shared.Fields;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * Where a stored class holds encrypted values, and how to find the records of one owner, as
 * persistence adapters need to remove the values left unreadable by an erasure.
 *
 * <p>Paths are dotted field names, such as {@code contact.phone}.
 */
record ErasableMapping(List<Value> values, OwnerMapping owner) {

    /**
     * @param field path of the {@code @PersonalData} field, as retention holds name it
     * @param storedPath path of the field holding its encrypted value
     */
    record Value(String field, String storedPath) {}

    /** The stored paths to clear, and those a retention hold keeps. */
    record Selection(List<String> clearable, List<String> held) {}

    /**
     * @param embedded whether a {@code @ProtectNested} object is stored inside the object declaring it
     * @param storedApart whether a class is persisted on its own, hence handled by its own mapping
     * @return empty if the class holds no encrypted value
     * @throws InvalidMappingException if some values cannot be reached, or their owner cannot be found
     */
    static Optional<ErasableMapping> of(
            Class<?> type, Predicate<Field> embedded, Predicate<Class<?>> storedApart) {
        List<Value> values = new Walk(embedded, storedApart, new HashSet<>()).values(type, "").toList();
        return values.isEmpty()
                ? Optional.empty()
                : Optional.of(new ErasableMapping(values, OwnerMapping.of(type)));
    }

    Selection select(Predicate<String> isHeld) {
        return new Selection(storedPaths(isHeld.negate()), storedPaths(isHeld));
    }

    private List<String> storedPaths(Predicate<String> selected) {
        return values.stream()
                .filter(value -> selected.test(value.field()))
                .map(Value::storedPath)
                .toList();
    }

    private record Walk(
            Predicate<Field> embedded, Predicate<Class<?>> storedApart, Set<Class<?>> enclosing) {

        Stream<Value> values(Class<?> type, String prefix) {
            if (!enclosing.add(type)) {
                return Stream.empty();
            }
            List<Value> values = Fields.of(type)
                    .flatMap(field -> valuesOf(field, prefix))
                    .toList();
            enclosing.remove(type);
            return values.stream();
        }

        private Stream<Value> valuesOf(Field field, String prefix) {
            if (isEncrypted(field)) {
                String storedIn = field.getAnnotation(PersonalData.class).storedIn();
                String stored = storedIn.isEmpty() ? field.getName() : storedIn;
                return Stream.of(new Value(prefix + field.getName(), prefix + stored));
            }
            if (!field.isAnnotationPresent(ProtectNested.class)) {
                return Stream.empty();
            }
            if (!isContainer(field.getType()) && embedded.test(field)) {
                return values(field.getType(), prefix + field.getName() + ".");
            }
            requireHandledElsewhere(field);
            return Stream.empty();
        }

        // Skipping values silently would report a subject as purged while some remain.
        private void requireHandledElsewhere(Field field) {
            boolean handled = elementType(field)
                    .filter(type -> storedApart.test(type) && OwnerMapping.isDeclaredBy(type)
                            || !mayHoldEncryptedValues(type, new HashSet<>()))
                    .isPresent();
            if (!handled) {
                throw new InvalidMappingException("Cannot reach the values held by "
                        + field.getDeclaringClass().getName() + "." + field.getName());
            }
        }

        private static boolean isEncrypted(Field field) {
            PersonalData personal = field.getAnnotation(PersonalData.class);
            return personal != null && personal.encrypted();
        }

        private static boolean isContainer(Class<?> type) {
            return type.isArray() || Collection.class.isAssignableFrom(type) || Map.class.isAssignableFrom(type);
        }

        private static Optional<Class<?>> elementType(Field field) {
            Class<?> type = field.getType();
            if (type.isArray()) {
                return Optional.of(type.getComponentType());
            }
            if (!isContainer(type)) {
                return Optional.of(type);
            }
            if (field.getGenericType() instanceof ParameterizedType generic) {
                Type[] arguments = generic.getActualTypeArguments();
                if (arguments[arguments.length - 1] instanceof Class<?> element) {
                    return Optional.of(element);
                }
            }
            return Optional.empty();
        }

        // An interface, an abstract class or Object may stand for any class.
        private static boolean mayHoldEncryptedValues(Class<?> type, Set<Class<?>> visited) {
            if (type == Object.class || type.isInterface() || Modifier.isAbstract(type.getModifiers())) {
                return true;
            }
            return visited.add(type) && Fields.of(type)
                    .anyMatch(field -> isEncrypted(field)
                            || field.isAnnotationPresent(ProtectNested.class)
                            && elementType(field)
                                    .map(element -> mayHoldEncryptedValues(element, visited))
                                    .orElse(true));
        }
    }
}
