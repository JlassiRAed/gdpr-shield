package io.github.jlassiraed.gdpr.core.protection.application;

import io.github.jlassiraed.gdpr.core.audit.domain.AuditAction;
import io.github.jlassiraed.gdpr.core.audit.domain.AuditEvent;
import io.github.jlassiraed.gdpr.core.audit.port.out.AuditSink;
import io.github.jlassiraed.gdpr.core.key.port.out.SubjectCipher;
import io.github.jlassiraed.gdpr.core.protection.domain.InvalidMappingException;
import io.github.jlassiraed.gdpr.core.protection.port.in.DataProtection;
import io.github.jlassiraed.gdpr.core.protection.port.out.BlindIndexer;
import io.github.jlassiraed.gdpr.core.protection.port.out.ValueCodec;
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

public final class DefaultDataProtection implements DataProtection {

    private final SubjectCipher cipher;
    private final DataSubjectResolver subjectResolver;
    private final Optional<BlindIndexer> blindIndexer;
    private final AuditSink auditSink;
    private final Clock clock;
    private final ProtectedClasses protectedClasses;
    private final ObjectGraph objectGraph;
    private final PersonalValues personalValues;

    private DefaultDataProtection(Builder builder) {
        this.cipher = builder.cipher;
        this.subjectResolver = builder.subjectResolver;
        this.blindIndexer = Optional.ofNullable(builder.blindIndexer);
        this.auditSink = builder.auditSink;
        this.clock = builder.clock;
        this.protectedClasses = new ProtectedClasses(new Codecs(builder.codecs));
        this.objectGraph = new ObjectGraph(protectedClasses);
        this.personalValues = new PersonalValues(protectedClasses, objectGraph);
    }

    /** @param subjectResolver finds the owner for the methods that are not given one */
    public static Builder builder(SubjectCipher cipher, DataSubjectResolver subjectResolver) {
        return new Builder(cipher, subjectResolver);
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
        return audited(AuditAction.REVEAL, entity, subjectId, () -> transform(
                entity, (field, owner) -> field.reveal(owner, cipher, subjectId)));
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
        return personalValues.of(entity);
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

    private SubjectId ownerOf(Object entity) {
        return subjectResolver.resolve(entity)
                .orElseThrow(() -> new SubjectResolutionException(
                        "No data subject can be determined for " + entity.getClass().getName()));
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
        auditSink.record(new AuditEvent(clock.instant(), action, subjectId, dataType, successful));
    }

    /** By default only built-in types are supported, nothing is audited and the UTC system clock is used. */
    public static final class Builder {

        private final SubjectCipher cipher;
        private final DataSubjectResolver subjectResolver;
        private final List<ValueCodec<?>> codecs = new ArrayList<>();
        private BlindIndexer blindIndexer;
        private AuditSink auditSink = event -> {};
        private Clock clock = Clock.systemUTC();

        private Builder(SubjectCipher cipher, DataSubjectResolver subjectResolver) {
            this.cipher = Objects.requireNonNull(cipher);
            this.subjectResolver = Objects.requireNonNull(subjectResolver);
        }

        /** Adds support for a type, or replaces the built-in codec of that type. */
        public Builder codec(ValueCodec<?> codec) {
            codecs.add(Objects.requireNonNull(codec));
            return this;
        }

        /** Needed by fields declaring {@code indexedIn}. */
        public Builder blindIndexer(BlindIndexer indexer) {
            this.blindIndexer = Objects.requireNonNull(indexer);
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

        public DefaultDataProtection build() {
            return new DefaultDataProtection(this);
        }
    }
}
