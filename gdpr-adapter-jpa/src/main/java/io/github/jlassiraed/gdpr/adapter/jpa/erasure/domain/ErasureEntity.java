package io.github.jlassiraed.gdpr.adapter.jpa.erasure.domain;

import io.github.jlassiraed.gdpr.core.erasure.domain.ErasureRecord;
import io.github.jlassiraed.gdpr.core.erasure.domain.ErasureStatus;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** One row per erasure request. Public only so that a persistence unit can register it. */
@Entity
@Table(name = "gdpr_erasure")
public class ErasureEntity {

    private static final String STEP_SEPARATOR = "\n";

    @Id
    @Column(name = "id", length = 36)
    private String id;

    @Column(name = "tenant", length = 128, nullable = false)
    private String tenant;

    @Column(name = "subject_id", length = 128, nullable = false)
    private String subjectId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 32, nullable = false)
    private ErasureStatus status;

    @Column(name = "requested_at", nullable = false)
    private Instant requestedAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "attempts", nullable = false)
    private int attempts;

    @Column(name = "failed_steps", length = 1000, nullable = false)
    private String failedSteps;

    @Column(name = "purged_at")
    private Instant purgedAt;

    protected ErasureEntity() {
    }

    public static ErasureEntity of(ErasureRecord record) {
        ErasureEntity entity = new ErasureEntity();
        entity.id = record.id().toString();
        entity.tenant = record.subjectId().tenant();
        entity.subjectId = record.subjectId().value();
        entity.status = record.status();
        entity.requestedAt = record.requestedAt();
        entity.updatedAt = record.updatedAt();
        entity.attempts = record.attempts();
        entity.failedSteps = String.join(STEP_SEPARATOR, record.failedSteps());
        entity.purgedAt = record.purgedAt().orElse(null);
        return entity;
    }

    public ErasureRecord toRecord() {
        List<String> steps = failedSteps == null || failedSteps.isEmpty()
                ? List.of()
                : Arrays.asList(failedSteps.split(STEP_SEPARATOR));
        return new ErasureRecord(UUID.fromString(id), new SubjectId(tenant, subjectId), status,
                requestedAt, updatedAt, attempts, steps, Optional.ofNullable(purgedAt));
    }
}
