package io.github.jlassiraed.gdpr.core.erasure.application;

import io.github.jlassiraed.gdpr.core.audit.domain.AuditAction;
import io.github.jlassiraed.gdpr.core.audit.domain.AuditEvent;
import io.github.jlassiraed.gdpr.core.audit.port.out.AuditSink;
import io.github.jlassiraed.gdpr.core.erasure.domain.ErasureRecord;
import io.github.jlassiraed.gdpr.core.erasure.domain.PurgeReport;
import io.github.jlassiraed.gdpr.core.erasure.port.out.ErasedDataPurge;
import io.github.jlassiraed.gdpr.core.erasure.port.out.ErasureRepository;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Removes the data of the subjects erased for longer than a delay. The delay cannot undo an
 * erasure: the key is already destroyed. The application chooses when to call {@link #purge}.
 */
public final class ErasedDataPurgeService {

    private static final System.Logger LOGGER = System.getLogger(ErasedDataPurgeService.class.getName());

    private enum Outcome {
        PURGED,
        HELD,
        FAILED
    }

    private final ErasureRepository records;
    private final List<ErasedDataPurge> purges;
    private final List<AuditSink> auditSinks;
    private final Duration delay;
    private final Clock clock;

    /** @param purges at least one: without any, a subject would be reported purged with its data kept */
    public ErasedDataPurgeService(
            ErasureRepository records,
            List<ErasedDataPurge> purges,
            List<AuditSink> auditSinks,
            Duration delay,
            Clock clock) {
        this.records = Objects.requireNonNull(records);
        this.purges = List.copyOf(purges);
        this.auditSinks = List.copyOf(auditSinks);
        this.delay = Objects.requireNonNull(delay);
        this.clock = Objects.requireNonNull(clock);
        if (this.purges.isEmpty()) {
            throw new IllegalArgumentException("No ErasedDataPurge to run");
        }
        if (delay.isNegative()) {
            throw new IllegalArgumentException("The purge delay cannot be negative");
        }
    }

    public PurgeReport purge() {
        Map<Outcome, List<SubjectId>> outcomes = new EnumMap<>(Outcome.class);
        records.findPurgeable(clock.instant().minus(delay))
                .forEach(record -> outcomes
                        .computeIfAbsent(purge(record), outcome -> new ArrayList<>())
                        .add(record.subjectId()));
        return new PurgeReport(
                outcomes.getOrDefault(Outcome.PURGED, List.of()),
                outcomes.getOrDefault(Outcome.HELD, List.of()),
                outcomes.getOrDefault(Outcome.FAILED, List.of()));
    }

    private Outcome purge(ErasureRecord record) {
        try {
            // Every purge runs, even when one of them keeps held values.
            boolean complete = purges.stream()
                    .map(purge -> purge.purge(record.subjectId()))
                    .reduce(true, Boolean::logicalAnd);
            if (!complete) {
                return Outcome.HELD;
            }
        } catch (RuntimeException e) {
            // Only the type is logged: the message of an application purge may hold personal data.
            LOGGER.log(System.Logger.Level.WARNING, "Purge of an erased subject failed: " + e.getClass().getName());
            audit(record.subjectId(), false);
            return Outcome.FAILED;
        }
        audit(record.subjectId(), true);
        records.save(record.purged(clock.instant()));
        return Outcome.PURGED;
    }

    private void audit(SubjectId subjectId, boolean successful) {
        AuditEvent event = new AuditEvent(clock.instant(), AuditAction.PURGE, subjectId, "", successful);
        auditSinks.forEach(sink -> sink.record(event));
    }
}
