package io.github.jlassiraed.gdpr.core.retention.application;

import io.github.jlassiraed.gdpr.core.protection.domain.InvalidMappingException;
import io.github.jlassiraed.gdpr.core.protection.domain.PersonalData;
import io.github.jlassiraed.gdpr.core.protection.domain.RetentionPeriod;
import io.github.jlassiraed.gdpr.core.retention.domain.ExpiredField;
import io.github.jlassiraed.gdpr.core.retention.domain.RetainedObject;
import io.github.jlassiraed.gdpr.core.retention.domain.RetentionReport;
import io.github.jlassiraed.gdpr.core.retention.port.out.RetentionHold;
import io.github.jlassiraed.gdpr.core.retention.port.out.RetentionSource;
import io.github.jlassiraed.gdpr.core.shared.Fields;
import java.lang.reflect.Field;
import java.time.Clock;
import java.time.Instant;
import java.time.Period;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

/**
 * Removes the values of the {@link RetentionPeriod} fields once expired. It removes data only: the
 * key of the subject, which protects their other data, is never touched.
 */
public final class RetentionService {

    private final List<RetentionHold> holds;
    private final Clock clock;

    public RetentionService(List<RetentionHold> holds, Clock clock) {
        this.holds = List.copyOf(holds);
        this.clock = Objects.requireNonNull(clock);
    }

    /** Reports what a purge would remove, without changing anything. */
    public RetentionReport dryRun(RetentionSource source) {
        try (Stream<RetainedObject> candidates = source.candidates()) {
            List<ExpiredField> expired = candidates
                    .flatMap(candidate -> expiredFields(candidate)
                            .map(field -> describe(candidate, field)))
                    .toList();
            return new RetentionReport(expired, true);
        }
    }

    /** Removes the expired values that nothing holds, and saves the changed objects. */
    public RetentionReport purge(RetentionSource source) {
        try (Stream<RetainedObject> candidates = source.candidates()) {
            List<ExpiredField> expired = candidates
                    .flatMap(candidate -> purge(candidate, source).stream())
                    .toList();
            return new RetentionReport(expired, false);
        }
    }

    private List<ExpiredField> purge(RetainedObject candidate, RetentionSource source) {
        List<Field> fields = expiredFields(candidate).toList();
        List<ExpiredField> report = fields.stream()
                .map(field -> describe(candidate, field))
                .toList();
        List<Field> removable = fields.stream()
                .filter(field -> !isHeld(candidate, field))
                .toList();
        removable.forEach(field -> remove(candidate.entity(), field));
        if (!removable.isEmpty()) {
            source.save(candidate.entity());
        }
        return report;
    }

    // A field already empty has nothing left to expire.
    private Stream<Field> expiredFields(RetainedObject candidate) {
        Instant now = clock.instant();
        return Fields.of(candidate.entity().getClass())
                .filter(field -> field.isAnnotationPresent(RetentionPeriod.class))
                .filter(field -> !expiry(candidate, field).isAfter(now))
                .filter(field -> storedFields(field)
                        .anyMatch(stored -> Fields.read(stored, candidate.entity()) != null));
    }

    private ExpiredField describe(RetainedObject candidate, Field field) {
        return new ExpiredField(
                candidate.subjectId(),
                candidate.entity().getClass().getSimpleName(),
                field.getName(),
                expiry(candidate, field),
                isHeld(candidate, field));
    }

    private boolean isHeld(RetainedObject candidate, Field field) {
        return holds.stream()
                .anyMatch(hold -> hold.holds(candidate.subjectId(), candidate.entity().getClass(), field.getName()));
    }

    private static Instant expiry(RetainedObject candidate, Field field) {
        Period period = Period.parse(field.getAnnotation(RetentionPeriod.class).value());
        return candidate.retainedSince().atZone(ZoneOffset.UTC).plus(period).toInstant();
    }

    // The field itself, and the ones holding its encrypted value and its fingerprint.
    private static Stream<Field> storedFields(Field field) {
        PersonalData annotation = field.getAnnotation(PersonalData.class);
        if (annotation == null) {
            return Stream.of(field);
        }
        return Stream.concat(
                Stream.of(field),
                Stream.of(annotation.storedIn(), annotation.indexedIn())
                        .filter(name -> !name.isEmpty())
                        .map(name -> Fields.declaredBeside(field, name).orElseThrow(() -> new InvalidMappingException(
                                "Missing field " + name + " beside " + field.getName()))));
    }

    private static void remove(Object entity, Field field) {
        storedFields(field).forEach(stored -> clear(entity, stored));
    }

    private static void clear(Object entity, Field field) {
        if (field.getType().isPrimitive()) {
            throw new InvalidMappingException("Cannot remove the value of primitive field " + field.getName());
        }
        Fields.write(field, entity, null);
    }
}
