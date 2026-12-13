package io.github.jlassiraed.gdpr.core.export.application;

import io.github.jlassiraed.gdpr.core.access.domain.GuardedOperation;
import io.github.jlassiraed.gdpr.core.access.port.out.AccessPolicy;
import io.github.jlassiraed.gdpr.core.audit.domain.AuditAction;
import io.github.jlassiraed.gdpr.core.audit.domain.AuditEvent;
import io.github.jlassiraed.gdpr.core.audit.port.out.AuditSink;
import io.github.jlassiraed.gdpr.core.export.domain.ExportedRecord;
import io.github.jlassiraed.gdpr.core.export.port.in.SubjectExport;
import io.github.jlassiraed.gdpr.core.export.port.out.PersonalDataSource;
import io.github.jlassiraed.gdpr.core.protection.port.in.DataProtection;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.time.Clock;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

/**
 * Exports the data of a subject from every source. Each object is decrypted through
 * {@link DataProtection#reveal(Object, SubjectId)}, which audits it as any other reveal.
 */
public final class ExportService implements SubjectExport {

    private final DataProtection protection;
    private final List<PersonalDataSource> sources;
    private final AccessPolicy accessPolicy;
    private final AuditSink auditSink;
    private final Clock clock;

    public ExportService(
            DataProtection protection,
            List<PersonalDataSource> sources,
            AccessPolicy accessPolicy,
            AuditSink auditSink,
            Clock clock) {
        this.protection = Objects.requireNonNull(protection);
        this.sources = List.copyOf(sources);
        this.accessPolicy = Objects.requireNonNull(accessPolicy);
        this.auditSink = Objects.requireNonNull(auditSink);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public Stream<ExportedRecord> export(SubjectId subjectId) {
        Objects.requireNonNull(subjectId);
        accessPolicy.check(GuardedOperation.EXPORT);
        // Audited when the export is asked for: the stream may be read only in part.
        auditSink.record(new AuditEvent(clock.instant(), AuditAction.EXPORT, subjectId, "", true));
        return sources.stream()
                .flatMap(source -> source.dataOf(subjectId)
                        .map(entity -> toRecord(source, protection.reveal(entity, subjectId))));
    }

    private ExportedRecord toRecord(PersonalDataSource source, Object entity) {
        return new ExportedRecord(source.name(), entity.getClass().getSimpleName(), protection.personalData(entity));
    }
}
