package io.github.jlassiraed.gdpr.core.facade.application;

import io.github.jlassiraed.gdpr.core.access.port.out.AccessPolicy;
import io.github.jlassiraed.gdpr.core.audit.application.CompositeAuditSink;
import io.github.jlassiraed.gdpr.core.audit.port.out.AuditSink;
import io.github.jlassiraed.gdpr.core.erasure.application.ErasureService;
import io.github.jlassiraed.gdpr.core.erasure.domain.ErasureRecord;
import io.github.jlassiraed.gdpr.core.erasure.port.in.SubjectErasure;
import io.github.jlassiraed.gdpr.core.erasure.port.out.ErasureRepository;
import io.github.jlassiraed.gdpr.core.erasure.port.out.ErasureStep;
import io.github.jlassiraed.gdpr.core.export.application.ExportService;
import io.github.jlassiraed.gdpr.core.export.domain.ExportedRecord;
import io.github.jlassiraed.gdpr.core.export.port.in.SubjectExport;
import io.github.jlassiraed.gdpr.core.export.port.out.PersonalDataSource;
import io.github.jlassiraed.gdpr.core.facade.port.in.Gdpr;
import io.github.jlassiraed.gdpr.core.key.port.out.SubjectCipher;
import io.github.jlassiraed.gdpr.core.protection.application.DefaultDataProtection;
import io.github.jlassiraed.gdpr.core.protection.port.in.DataProtection;
import io.github.jlassiraed.gdpr.core.protection.port.out.BlindIndexer;
import io.github.jlassiraed.gdpr.core.protection.port.out.ValueCodec;
import io.github.jlassiraed.gdpr.core.subject.application.AnnotationDataSubjectResolver;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import io.github.jlassiraed.gdpr.core.subject.port.out.DataSubjectResolver;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

/**
 * Gathers protection, erasure and export behind {@link Gdpr}. It holds no logic: it is the only
 * place of the core that assembles use cases of several concepts.
 */
public final class DefaultGdpr implements Gdpr {

    private final DataProtection protection;
    private final SubjectErasure erasure;
    private final SubjectExport export;

    private DefaultGdpr(DataProtection protection, SubjectErasure erasure, SubjectExport export) {
        this.protection = protection;
        this.erasure = erasure;
        this.export = export;
    }

    /** The erasure records must outlive a restart in production, so that unfinished erasures are retried. */
    public static Builder builder(SubjectCipher cipher, ErasureRepository erasureRepository) {
        return new Builder(cipher, erasureRepository);
    }

    @Override
    public <T> T protect(T entity, SubjectId subjectId) {
        return protection.protect(entity, subjectId);
    }

    @Override
    public <T> T reveal(T entity, SubjectId subjectId) {
        return protection.reveal(entity, subjectId);
    }

    @Override
    public <T> T protect(T entity) {
        return protection.protect(entity);
    }

    @Override
    public <T> T reveal(T entity) {
        return protection.reveal(entity);
    }

    @Override
    public boolean hasPersonalData(Class<?> type) {
        return protection.hasPersonalData(type);
    }

    @Override
    public boolean isProtected(Object entity) {
        return protection.isProtected(entity);
    }

    @Override
    public void validate(Class<?> type) {
        protection.validate(type);
    }

    @Override
    public Map<String, Object> personalData(Object entity) {
        return protection.personalData(entity);
    }

    @Override
    public List<String> searchFingerprints(String tenant, Class<?> type, String field, Object value) {
        return protection.searchFingerprints(tenant, type, field, value);
    }

    @Override
    public Stream<ExportedRecord> export(SubjectId subjectId) {
        return export.export(subjectId);
    }

    @Override
    public ErasureRecord forget(SubjectId subjectId) {
        return erasure.forget(subjectId);
    }

    @Override
    public List<ErasureRecord> retryErasures() {
        return erasure.retryErasures();
    }

    /** By default, the owner is read from the annotations and only built-in types are supported. */
    public static final class Builder {

        private final SubjectCipher cipher;
        private final ErasureRepository erasureRepository;
        private final List<ValueCodec<?>> codecs = new ArrayList<>();
        private final List<ErasureStep> erasureSteps = new ArrayList<>();
        private final List<AuditSink> auditSinks = new ArrayList<>();
        private final List<PersonalDataSource> dataSources = new ArrayList<>();
        private BlindIndexer blindIndexer;
        private DataSubjectResolver subjectResolver = new AnnotationDataSubjectResolver();
        private AccessPolicy accessPolicy = AccessPolicy.ALLOW_ALL;
        private Clock clock = Clock.systemUTC();

        private Builder(SubjectCipher cipher, ErasureRepository erasureRepository) {
            this.cipher = Objects.requireNonNull(cipher);
            this.erasureRepository = Objects.requireNonNull(erasureRepository);
        }

        /** Asked before every erasure and export. By default every caller is allowed. */
        public Builder accessPolicy(AccessPolicy policy) {
            this.accessPolicy = Objects.requireNonNull(policy);
            return this;
        }

        /** Dates the audit events and the erasure records. By default the UTC system clock. */
        public Builder clock(Clock clock) {
            this.clock = Objects.requireNonNull(clock);
            return this;
        }

        public Builder erasureStep(ErasureStep step) {
            erasureSteps.add(Objects.requireNonNull(step));
            return this;
        }

        public Builder auditSink(AuditSink sink) {
            auditSinks.add(Objects.requireNonNull(sink));
            return this;
        }

        public Builder dataSource(PersonalDataSource source) {
            dataSources.add(Objects.requireNonNull(source));
            return this;
        }

        /** Needed by fields declaring {@code indexedIn}. */
        public Builder blindIndexer(BlindIndexer indexer) {
            this.blindIndexer = Objects.requireNonNull(indexer);
            return this;
        }

        public Builder subjectResolver(DataSubjectResolver resolver) {
            this.subjectResolver = Objects.requireNonNull(resolver);
            return this;
        }

        /** Adds support for a type, or replaces the built-in codec of that type. */
        public Builder codec(ValueCodec<?> codec) {
            codecs.add(Objects.requireNonNull(codec));
            return this;
        }

        public DefaultGdpr build() {
            AuditSink audit = new CompositeAuditSink(auditSinks);
            DataProtection protection = protection(audit);
            return new DefaultGdpr(
                    protection,
                    erasure(audit),
                    new ExportService(protection, dataSources, accessPolicy, audit, clock));
        }

        private DataProtection protection(AuditSink audit) {
            DefaultDataProtection.Builder protection = DefaultDataProtection.builder(cipher, subjectResolver)
                    .auditSink(audit)
                    .clock(clock);
            codecs.forEach(protection::codec);
            if (blindIndexer != null) {
                protection.blindIndexer(blindIndexer);
            }
            return protection.build();
        }

        private SubjectErasure erasure(AuditSink audit) {
            ErasureService.Builder erasure = ErasureService.builder(cipher, erasureRepository)
                    .accessPolicy(accessPolicy)
                    .auditSink(audit)
                    .clock(clock);
            erasureSteps.forEach(erasure::step);
            return erasure.build();
        }
    }
}
