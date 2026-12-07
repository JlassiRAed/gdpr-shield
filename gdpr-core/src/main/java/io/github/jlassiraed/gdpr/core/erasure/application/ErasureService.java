package io.github.jlassiraed.gdpr.core.erasure.application;

import io.github.jlassiraed.gdpr.core.erasure.domain.ErasureRecord;
import io.github.jlassiraed.gdpr.core.erasure.domain.ErasureStatus;
import io.github.jlassiraed.gdpr.core.erasure.port.out.ErasureRepository;
import io.github.jlassiraed.gdpr.core.erasure.port.out.ErasureStep;
import io.github.jlassiraed.gdpr.core.key.port.out.SubjectCipher;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.time.Clock;
import java.util.List;
import java.util.Objects;

/** Destroys the key of a subject, then runs the further steps, keeping track of the outcome. */
public final class ErasureService {

    private static final String KEY_STEP = "key";

    private final SubjectCipher cipher;
    private final ErasureRepository records;
    private final List<ErasureStep> steps;
    private final Clock clock = Clock.systemUTC();

    public ErasureService(SubjectCipher cipher, ErasureRepository records, List<ErasureStep> steps) {
        this.cipher = Objects.requireNonNull(cipher);
        this.records = Objects.requireNonNull(records);
        this.steps = List.copyOf(steps);
    }

    public ErasureRecord erase(SubjectId subjectId) {
        ErasureRecord requested = ErasureRecord.requested(subjectId, clock.instant());
        records.save(requested);
        return run(requested);
    }

    /** Runs every unfinished erasure again, and returns their new state. */
    public List<ErasureRecord> retryUnfinished() {
        return records.findUnfinished().stream()
                .map(this::run)
                .toList();
    }

    private ErasureRecord run(ErasureRecord record) {
        ErasureRecord processing = record.processing(clock.instant());
        records.save(processing);
        ErasureRecord finished = execute(processing);
        records.save(finished);
        return finished;
    }

    private ErasureRecord execute(ErasureRecord record) {
        try {
            cipher.destroyKey(record.subjectId());
        } catch (RuntimeException e) {
            // The cause is not recorded: only names that are known to hold no personal data are.
            return record.finished(ErasureStatus.FAILED, List.of(KEY_STEP), clock.instant());
        }
        List<String> failures = steps.stream()
                .filter(step -> !succeeds(step, record.subjectId()))
                .map(ErasureStep::name)
                .toList();
        ErasureStatus outcome = failures.isEmpty() ? ErasureStatus.COMPLETED : ErasureStatus.PARTIALLY_COMPLETED;
        return record.finished(outcome, failures, clock.instant());
    }

    // One failing step must not prevent the others from running.
    private static boolean succeeds(ErasureStep step, SubjectId subjectId) {
        try {
            step.erase(subjectId);
            return true;
        } catch (RuntimeException e) {
            return false;
        }
    }
}
