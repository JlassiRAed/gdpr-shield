package io.github.jlassiraed.gdpr.core.governance.application;

import io.github.jlassiraed.gdpr.core.governance.domain.CoverageReport;
import io.github.jlassiraed.gdpr.core.governance.domain.PersonalFieldDescription;
import io.github.jlassiraed.gdpr.core.protection.domain.PersonalData;
import io.github.jlassiraed.gdpr.core.protection.domain.ProtectNested;
import io.github.jlassiraed.gdpr.core.protection.domain.RetentionPeriod;
import io.github.jlassiraed.gdpr.core.shared.Fields;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.time.Period;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/** Lists the personal data declared by classes, and the fields that may have been forgotten. */
public final class PersonalDataInventory {

    private static final Pattern SUSPICIOUS_NAME = Pattern.compile(
            "(?i).*(e?mail|phone|mobile|firstname|lastname|fullname|surname|address|street|birth"
                    + "|iban|passport|nationalid|ssn|salary).*");

    private PersonalDataInventory() {}

    public static CoverageReport of(Class<?>... types) {
        List<PersonalFieldDescription> declared = fields(types)
                .filter(field -> field.isAnnotationPresent(PersonalData.class))
                .map(PersonalDataInventory::describe)
                .toList();
        return new CoverageReport(declared, suspected(types));
    }

    private static Stream<Field> fields(Class<?>[] types) {
        return Arrays.stream(types).flatMap(Fields::of);
    }

    private static List<String> suspected(Class<?>[] types) {
        List<String> companions = fields(types)
                .map(field -> field.getAnnotation(PersonalData.class))
                .filter(Objects::nonNull)
                .flatMap(annotation -> Stream.of(annotation.storedIn(), annotation.indexedIn()))
                .toList();
        return fields(types)
                .filter(field -> !Modifier.isStatic(field.getModifiers()))
                .filter(field -> !field.isAnnotationPresent(PersonalData.class))
                .filter(field -> !field.isAnnotationPresent(ProtectNested.class))
                .filter(field -> !companions.contains(field.getName()))
                .filter(field -> SUSPICIOUS_NAME.matcher(field.getName()).matches())
                .map(field -> field.getDeclaringClass().getSimpleName() + "." + field.getName())
                .toList();
    }

    private static PersonalFieldDescription describe(Field field) {
        PersonalData annotation = field.getAnnotation(PersonalData.class);
        Optional<Period> retention = Optional.ofNullable(field.getAnnotation(RetentionPeriod.class))
                .map(period -> Period.parse(period.value()));
        return new PersonalFieldDescription(
                field.getDeclaringClass().getSimpleName(),
                field.getName(),
                annotation.category(),
                annotation.purpose(),
                retention,
                annotation.encrypted(),
                !annotation.indexedIn().isEmpty());
    }
}
