package io.github.jlassiraed.gdpr.core.protection.application;

import io.github.jlassiraed.gdpr.core.protection.domain.InvalidMappingException;
import io.github.jlassiraed.gdpr.core.protection.domain.PersonalData;
import io.github.jlassiraed.gdpr.core.protection.domain.ProtectNested;
import io.github.jlassiraed.gdpr.core.protection.domain.RetentionPeriod;
import io.github.jlassiraed.gdpr.core.protection.port.out.ValueCodec;
import io.github.jlassiraed.gdpr.core.shared.Fields;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.time.Period;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Stream;

/** Reads and validates the annotated fields of each class, once. */
final class ProtectedClasses {

    /**
     * @param encrypted the fields to encrypt
     * @param clear the personal fields kept in clear
     * @param nested the fields leading to further objects
     */
    record Mapping(List<ProtectedField> encrypted, List<Field> clear, List<Field> nested) {}

    private final Codecs codecs;
    private final ClassValue<Mapping> cache = new ClassValue<>() {
        @Override
        protected Mapping computeValue(Class<?> type) {
            return inspect(type);
        }
    };

    private final ClassValue<Boolean> declaring = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            return Fields.of(type).anyMatch(field -> isEncrypted(field) || isNested(field));
        }
    };

    ProtectedClasses(Codecs codecs) {
        this.codecs = codecs;
    }

    Mapping mappingOf(Class<?> type) {
        return cache.get(type);
    }

    // Asked for every entity a persistence framework handles, hence cached.
    boolean declaresPersonalData(Class<?> type) {
        return declaring.get(type);
    }

    private static boolean isPersonalData(Field field) {
        return field.isAnnotationPresent(PersonalData.class);
    }

    private static boolean isEncrypted(Field field) {
        return isPersonalData(field) && field.getAnnotation(PersonalData.class).encrypted();
    }

    private static boolean isClear(Field field) {
        return isPersonalData(field) && !isEncrypted(field);
    }

    private static boolean isNested(Field field) {
        return field.isAnnotationPresent(ProtectNested.class);
    }

    private Mapping inspect(Class<?> type) {
        Fields.of(type).forEach(ProtectedClasses::checkRetention);
        Mapping mapping = new Mapping(
                Fields.of(type)
                        .filter(ProtectedClasses::isEncrypted)
                        .map(this::toProtectedField)
                        .toList(),
                accessibleFields(type, ProtectedClasses::isClear),
                accessibleFields(type, ProtectedClasses::isNested));
        // Silently doing nothing would let the caller believe the object is protected.
        if (mapping.encrypted().isEmpty() && mapping.clear().isEmpty() && mapping.nested().isEmpty()) {
            throw new InvalidMappingException("No @PersonalData field in " + type.getName());
        }
        List<Field> written = mapping.encrypted().stream()
                .flatMap(field -> Stream.concat(Stream.of(field.target()), field.index().stream()))
                .toList();
        if (written.stream().distinct().count() < written.size()) {
            throw new InvalidMappingException("Two fields share a storedIn or indexedIn field in " + type.getName());
        }
        return mapping;
    }

    private static List<Field> accessibleFields(Class<?> type, Predicate<Field> selected) {
        return Fields.of(type)
                .filter(selected)
                .map(ProtectedClasses::accessible)
                .toList();
    }

    private ProtectedField toProtectedField(Field source) {
        makeWritable(source);
        if (source.getType().isPrimitive()) {
            throw invalid(source, "must use a wrapper type instead of a primitive");
        }
        PersonalData annotation = source.getAnnotation(PersonalData.class);
        if (annotation.paddedTo() < 0) {
            throw invalid(source, "cannot have a negative padding");
        }
        ValueCodec<Object> codec = codecs.forType(source.getGenericType())
                .orElseThrow(() -> invalid(source, "has an unsupported type"));
        Optional<Field> index = Optional.of(annotation.indexedIn())
                .filter(name -> !name.isEmpty())
                .map(name -> companion(source, name));
        return new ProtectedField(source, targetOf(source), index, codec, annotation.paddedTo());
    }

    private static Field targetOf(Field source) {
        String companion = source.getAnnotation(PersonalData.class).storedIn();
        if (companion.isEmpty()) {
            if (source.getType() != String.class) {
                throw invalid(source, "is not a String and needs storedIn");
            }
            return source;
        }
        return companion(source, companion);
    }

    private static Field companion(Field source, String name) {
        Field companion = Fields.declaredBeside(source, name)
                .orElseThrow(() -> invalid(source, "refers to a missing field " + name));
        if (companion.getType() != String.class || isPersonalData(companion)) {
            throw invalid(source, "needs a String field without @PersonalData as " + name);
        }
        makeWritable(companion);
        return companion;
    }

    private static void checkRetention(Field field) {
        RetentionPeriod retention = field.getAnnotation(RetentionPeriod.class);
        if (retention == null) {
            return;
        }
        try {
            Period.parse(retention.value());
        } catch (DateTimeParseException e) {
            throw invalid(field, "has a retention period that is not like P3Y or P6M");
        }
    }

    private static void makeWritable(Field field) {
        int modifiers = field.getModifiers();
        if (Modifier.isStatic(modifiers) || Modifier.isFinal(modifiers)) {
            throw invalid(field, "must be neither static nor final");
        }
        accessible(field);
    }

    private static Field accessible(Field field) {
        if (!field.trySetAccessible()) {
            throw invalid(field, "is not accessible: open its package to Spring GDPR");
        }
        return field;
    }

    private static InvalidMappingException invalid(Field field, String problem) {
        return new InvalidMappingException(
                "Field " + field.getDeclaringClass().getName() + "." + field.getName() + " " + problem);
    }
}
