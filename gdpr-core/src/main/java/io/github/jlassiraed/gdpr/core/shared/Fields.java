package io.github.jlassiraed.gdpr.core.shared;

import io.github.jlassiraed.gdpr.core.GdprException;
import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

/** Reflective access to fields, shared by the concepts of the core. Not meant for other modules. */
public final class Fields {

    private Fields() {}

    /** The fields declared by the class and its superclasses. */
    public static Stream<Field> of(Class<?> type) {
        return Stream.<Class<?>>iterate(type, Objects::nonNull, Class::getSuperclass)
                .flatMap(declaring -> Arrays.stream(declaring.getDeclaredFields()));
    }

    /** The field of this name declared by the same class, such as a {@code storedIn} companion. */
    public static Optional<Field> declaredBeside(Field field, String name) {
        try {
            return Optional.of(field.getDeclaringClass().getDeclaredField(name));
        } catch (NoSuchFieldException e) {
            return Optional.empty();
        }
    }

    public static Object read(Field field, Object target) {
        requireAccessible(field);
        try {
            return field.get(target);
        } catch (IllegalAccessException e) {
            throw new GdprException("Cannot read field " + field.getName(), e);
        }
    }

    public static void write(Field field, Object target, Object value) {
        requireAccessible(field);
        try {
            field.set(target, value);
        } catch (IllegalAccessException e) {
            throw new GdprException("Cannot write field " + field.getName(), e);
        }
    }

    private static void requireAccessible(Field field) {
        if (!field.trySetAccessible()) {
            throw new GdprException("Field " + field.getName() + " is not accessible");
        }
    }
}
