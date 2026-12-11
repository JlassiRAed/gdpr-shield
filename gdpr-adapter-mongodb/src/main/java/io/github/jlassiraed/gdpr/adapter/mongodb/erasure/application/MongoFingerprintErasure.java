package io.github.jlassiraed.gdpr.adapter.mongodb.erasure.application;

import com.mongodb.MongoException;
import io.github.jlassiraed.gdpr.core.StorageException;
import io.github.jlassiraed.gdpr.core.erasure.port.out.ErasureStep;
import io.github.jlassiraed.gdpr.core.protection.domain.FingerprintMapping;
import io.github.jlassiraed.gdpr.core.protection.domain.InvalidMappingException;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;
import org.springframework.dao.DataAccessException;
import org.springframework.data.mongodb.core.MongoOperations;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

/**
 * Removes the search fingerprints of an erased subject, which destroying the key leaves behind.
 *
 * <p>The documents of the subject are found through {@code @DataSubjectId}. A document class with
 * fingerprints whose owner cannot be queried, such as one reached through a database reference,
 * makes the step fail: write your own step for it.
 */
public final class MongoFingerprintErasure implements ErasureStep {

    private final MongoOperations mongo;
    private final Supplier<? extends Collection<Class<?>>> documentTypes;

    /** @param documentTypes every class stored in its own collection, read at each erasure */
    public MongoFingerprintErasure(
            MongoOperations mongo, Supplier<? extends Collection<Class<?>>> documentTypes) {
        this.mongo = Objects.requireNonNull(mongo);
        this.documentTypes = Objects.requireNonNull(documentTypes);
    }

    @Override
    public String name() {
        return "mongodb-fingerprints";
    }

    @Override
    public void erase(SubjectId subjectId) {
        try {
            documentTypes.get().forEach(type -> erase(type, subjectId));
        } catch (DataAccessException | MongoException e) {
            // The cause is dropped: database messages often quote the subject identifier.
            throw new StorageException("Cannot remove the fingerprints: " + e.getClass().getSimpleName());
        }
    }

    private void erase(Class<?> type, SubjectId subjectId) {
        FingerprintMapping.of(type, field -> true).ifPresent(mapping -> {
            // A database reference only stores an identifier: a query cannot follow it to the owner.
            if (mapping.isOwnedThroughReference()) {
                throw new InvalidMappingException(
                        "Cannot find the owner of the fingerprints held by " + type.getName());
            }
            mapping.criteriaFor(subjectId)
                    .ifPresent(criteria -> unset(type, mapping.fingerprintPaths(), criteria));
        });
    }

    private void unset(Class<?> type, List<String> fingerprints, Map<String, Object> criteria) {
        Criteria[] conditions = criteria.entrySet().stream()
                .map(entry -> Criteria.where(entry.getKey()).is(entry.getValue()))
                .toArray(Criteria[]::new);
        Update update = new Update();
        fingerprints.forEach(update::unset);
        mongo.updateMulti(new Query(new Criteria().andOperator(conditions)), update, type);
    }
}
