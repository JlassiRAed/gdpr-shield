package io.github.jlassiraed.gdpr.core.erasure.application;

import io.github.jlassiraed.gdpr.core.access.domain.GuardedOperation;
import io.github.jlassiraed.gdpr.core.access.port.out.AccessPolicy;
import io.github.jlassiraed.gdpr.core.audit.domain.AuditAction;
import io.github.jlassiraed.gdpr.core.audit.domain.AuditEvent;
import io.github.jlassiraed.gdpr.core.audit.port.out.AuditSink;
import io.github.jlassiraed.gdpr.core.erasure.domain.ErasureIncompleteException;
import io.github.jlassiraed.gdpr.core.erasure.domain.ErasureRecord;
import io.github.jlassiraed.gdpr.core.erasure.domain.ErasureStatus;
import io.github.jlassiraed.gdpr.core.erasure.port.in.SubjectErasure;
import io.github.jlassiraed.gdpr.core.erasure.port.out.ErasureRepository;
import io.github.jlassiraed.gdpr.core.erasure.port.out.ErasureStep;
import io.github.jlassiraed.gdpr.core.key.port.out.SubjectCipher;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Destroys the key of a subject, then runs the further steps, keeping track of the outcome. */
public final class ErasureService implements SubjectErasure {

    private static final String KEY_STEP = "key";

    private final SubjectCipher cipher;
    private final ErasureRepository records;
    private final List<ErasureStep> steps;
    private final AccessPolicy accessPolicy;
    private final AuditSink auditSink;
    private final Clock clock;

    private ErasureService(Builder builder) {
        this.cipher = builder.cipher;
        this.records = builder.records;
        this.steps = List.copyOf(builder.steps);
        this.accessPolicy = builder.accessPolicy;
        this.auditSink = builder.auditSink;
        this.clock = builder.clock;
    }

    /** The erasure records must outlive a restart in production, so that unfinished erasures are retried. */
    public static Builder builder(SubjectCipher cipher, ErasureRepository records) {
        return new Builder(cipher, records);
    }

    @Override
    public ErasureRecord forget(SubjectId subjectId) {
        Objects.requireNonNull(subjectId);
        accessPolicy.check(GuardedOperation.ERASURE);
        ErasureRecord record = erase(subjectId);
        boolean completed = record.status() == ErasureStatus.COMPLETED;
        auditSink.record(new AuditEvent(clock.instant(), AuditAction.FORGET, subjectId, "", completed));
        if (!completed) {
            throw new ErasureIncompleteException(record);
        }
        return record;
    }

    @Override
    public List<ErasureRecord> retryErasures() {
        accessPolicy.check(GuardedOperation.ERASURE);
        return retryUnfinished();
    }

    ErasureRecord erase(SubjectId subjectId) {
        ErasureRecord requested = ErasureRecord.requested(subjectId, clock.instant());
        records.save(requested);
        return run(requested);
    }

    List<ErasureRecord> retryUnfinished() {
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

    /** By default every caller is allowed, nothing is audited and the UTC system clock is used. */
    public static final class Builder {

        private final SubjectCipher cipher;
        private final ErasureRepository records;
        private final List<ErasureStep> steps = new ArrayList<>();
        private AccessPolicy accessPolicy = AccessPolicy.ALLOW_ALL;
        private AuditSink auditSink = event -> {};
        private Clock clock = Clock.systemUTC();

        private Builder(SubjectCipher cipher, ErasureRepository records) {
            this.cipher = Objects.requireNonNull(cipher);
            this.records = Objects.requireNonNull(records);
        }

        public Builder step(ErasureStep step) {
            steps.add(Objects.requireNonNull(step));
            return this;
        }

        public Builder accessPolicy(AccessPolicy policy) {
            this.accessPolicy = Objects.requireNonNull(policy);
            return this;
        }

        public Builder auditSink(AuditSink sink) {
            this.auditSink = Objects.requireNonNull(sink);
            return this;
        }

        public Builder clock(Clock clock) {
            this.clock = Objects.requireNonNull(clock);
            return this;
        }

        public ErasureService build() {
            return new ErasureService(this);
        }
    }
}
