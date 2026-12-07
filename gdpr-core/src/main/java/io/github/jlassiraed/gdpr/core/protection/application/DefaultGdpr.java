package io.github.jlassiraed.gdpr.core.protection.application;

import io.github.jlassiraed.gdpr.core.access.domain.GuardedOperation;
import io.github.jlassiraed.gdpr.core.access.port.out.AccessPolicy;
import io.github.jlassiraed.gdpr.core.audit.domain.AuditAction;
import io.github.jlassiraed.gdpr.core.audit.domain.AuditEvent;
import io.github.jlassiraed.gdpr.core.audit.port.out.AuditSink;
import io.github.jlassiraed.gdpr.core.erasure.application.ErasureService;
import io.github.jlassiraed.gdpr.core.erasure.domain.ErasureIncompleteException;
import io.github.jlassiraed.gdpr.core.erasure.domain.ErasureRecord;
import io.github.jlassiraed.gdpr.core.erasure.domain.ErasureStatus;
import io.github.jlassiraed.gdpr.core.erasure.port.out.ErasureRepository;
import io.github.jlassiraed.gdpr.core.erasure.port.out.ErasureStep;
import io.github.jlassiraed.gdpr.core.export.domain.ExportedRecord;
import io.github.jlassiraed.gdpr.core.export.port.out.PersonalDataSource;
import io.github.jlassiraed.gdpr.core.key.port.out.SubjectCipher;
import io.github.jlassiraed.gdpr.core.protection.domain.InvalidMappingException;
import io.github.jlassiraed.gdpr.core.protection.port.in.Gdpr;
import io.github.jlassiraed.gdpr.core.protection.port.out.BlindIndexer;
import io.github.jlassiraed.gdpr.core.protection.port.out.ValueCodec;
import io.github.jlassiraed.gdpr.core.subject.application.AnnotationDataSubjectResolver;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectResolutionException;
import io.github.jlassiraed.gdpr.core.subject.port.out.DataSubjectResolver;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.Supplier;
import java.util.stream.Stream;

public final class DefaultGdpr implements Gdpr {

    private final SubjectCipher cipher;
    private final DataSubjectResolver subjectResolver;
    private final Optional<BlindIndexer> blindIndexer;
    private final List<AuditSink> auditSinks;
    private final List<PersonalDataSource> dataSources;
    private final ProtectedClasses protectedClasses;
    private final ObjectGraph objectGraph;
    private final ExportMapper exportMapper;
    private final Clock clock = Clock.systemUTC();
    private final ErasureService erasures;
    private final AccessPolicy accessPolicy;

    private DefaultGdpr(Builder builder) {
        this.cipher = builder.cipher;
        this.erasures = new ErasureService(builder.cipher, builder.erasureRepository, builder.erasureSteps);
        this.subjectResolver = builder.subjectResolver;
        this.accessPolicy = builder.accessPolicy;
        this.blindIndexer = Optional.ofNullable(builder.blindIndexer);
        this.auditSinks = List.copyOf(builder.auditSinks);
        this.dataSources = List.copyOf(builder.dataSources);
        this.protectedClasses = new ProtectedClasses(new Codecs(builder.codecs));
        this.objectGraph = new ObjectGraph(protectedClasses);
        this.exportMapper = new ExportMapper(protectedClasses, objectGraph);
    }

    /** The erasure records must outlive a restart in production, so that unfinished erasures are retried. */
    public static Builder builder(SubjectCipher cipher, ErasureRepository erasureRepository) {
        return new Builder(cipher, erasureRepository);
    }

    @Override
    public <T> T protect(T entity, SubjectId subjectId) {
        Objects.requireNonNull(subjectId);
        return audited(AuditAction.PROTECT, entity, subjectId, () -> transform(
                entity, (field, owner) -> field.protect(owner, cipher, blindIndexer, subjectId)));
    }

    @Override
    public <T> T reveal(T entity, SubjectId subjectId) {
        Objects.requireNonNull(subjectId);
        return audited(AuditAction.REVEAL, entity, subjectId, () -> decrypt(entity, subjectId));
    }

    @Override
    public <T> T protect(T entity) {
        return protect(entity, ownerOf(entity));
    }

    @Override
    public <T> T reveal(T entity) {
        return reveal(entity, ownerOf(entity));
    }

    @Override
    public boolean hasPersonalData(Class<?> type) {
        return protectedClasses.declaresPersonalData(type);
    }

    @Override
    public boolean isProtected(Object entity) {
        return objectGraph.nodesFrom(entity).stream()
                .noneMatch(node -> protectedClasses.mappingOf(node.object().getClass()).encrypted().stream()
                        .anyMatch(field -> field.holdsClearValue(node.object())));
    }

    @Override
    public void validate(Class<?> type) {
        boolean searchable = protectedClasses.mappingOf(type).encrypted().stream()
                .anyMatch(field -> field.index().isPresent());
        if (searchable && blindIndexer.isEmpty()) {
            throw new InvalidMappingException(type.getName() + " has searchable fields: configure a blind indexer");
        }
    }

    @Override
    public Map<String, Object> personalData(Object entity) {
        return exportMapper.toRecord("", entity).data();
    }

    @Override
    public List<String> searchFingerprints(String tenant, Class<?> type, String field, Object value) {
        return protectedClasses.mappingOf(type).encrypted().stream()
                .filter(candidate -> candidate.index().isPresent() && candidate.source().getName().equals(field))
                .findFirst()
                .orElseThrow(() -> new InvalidMappingException(
                        "Field " + field + " of " + type.getName() + " is not searchable"))
                .fingerprints(blindIndexer, tenant, value);
    }

    @Override
    public Stream<ExportedRecord> export(SubjectId subjectId) {
        Objects.requireNonNull(subjectId);
        accessPolicy.check(GuardedOperation.EXPORT);
        // Audited when the export is asked for: the stream may be read only in part.
        audit(AuditAction.EXPORT, subjectId, "", true);
        return dataSources.stream()
                .flatMap(source -> source.dataOf(subjectId)
                        .map(entity -> exportMapper.toRecord(source.name(), decrypt(entity, subjectId))));
    }

    @Override
    public ErasureRecord forget(SubjectId subjectId) {
        Objects.requireNonNull(subjectId);
        accessPolicy.check(GuardedOperation.ERASURE);
        ErasureRecord record = erasures.erase(subjectId);
        boolean completed = record.status() == ErasureStatus.COMPLETED;
        audit(AuditAction.FORGET, subjectId, "", completed);
        if (!completed) {
            throw new ErasureIncompleteException(record);
        }
        return record;
    }

    @Override
    public List<ErasureRecord> retryErasures() {
        accessPolicy.check(GuardedOperation.ERASURE);
        return erasures.retryUnfinished();
    }

    private SubjectId ownerOf(Object entity) {
        return subjectResolver.resolve(entity)
                .orElseThrow(() -> new SubjectResolutionException(
                        "No data subject can be determined for " + entity.getClass().getName()));
    }

    private <T> T decrypt(T entity, SubjectId subjectId) {
        return transform(entity, (field, owner) -> field.reveal(owner, cipher, subjectId));
    }

    private <T> T transform(T entity, BiFunction<ProtectedField, Object, List<FieldWrite>> operation) {
        record Pending(Object owner, FieldWrite write) {}
        // Every new value is computed before the first write, so a failure leaves the objects intact.
        List<Pending> writes = objectGraph.nodesFrom(entity).stream()
                .flatMap(node -> protectedClasses.mappingOf(node.object().getClass()).encrypted().stream()
                        .flatMap(field -> operation.apply(field, node.object()).stream())
                        .map(write -> new Pending(node.object(), write)))
                .toList();
        writes.forEach(pending -> pending.write().applyTo(pending.owner()));
        return entity;
    }

    private <T> T audited(AuditAction action, Object entity, SubjectId subjectId, Supplier<T> work) {
        String type = entity.getClass().getSimpleName();
        T result;
        try {
            result = work.get();
        } catch (RuntimeException e) {
            audit(action, subjectId, type, false);
            throw e;
        }
        audit(action, subjectId, type, true);
        return result;
    }

    private void audit(AuditAction action, SubjectId subjectId, String dataType, boolean successful) {
        if (auditSinks.isEmpty()) {
            return;
        }
        AuditEvent event = new AuditEvent(clock.instant(), action, subjectId, dataType, successful);
        auditSinks.forEach(sink -> sink.record(event));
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

        private Builder(SubjectCipher cipher, ErasureRepository erasureRepository) {
            this.cipher = Objects.requireNonNull(cipher);
            this.erasureRepository = Objects.requireNonNull(erasureRepository);
        }

        /** Asked before every erasure and export. By default every caller is allowed. */
        public Builder accessPolicy(AccessPolicy policy) {
            this.accessPolicy = Objects.requireNonNull(policy);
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
            return new DefaultGdpr(this);
        }
    }
}
