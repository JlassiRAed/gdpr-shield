package io.github.jlassiraed.gdpr.adapter.mongodb.erasure.application;

import com.mongodb.MongoException;
import io.github.jlassiraed.gdpr.core.StorageException;
import io.github.jlassiraed.gdpr.core.erasure.domain.RecordCleanup;
import io.github.jlassiraed.gdpr.core.erasure.port.out.SubjectRecordStore;
import java.lang.reflect.Field;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Stream;
import org.springframework.dao.DataAccessException;
import org.springframework.data.mongodb.core.MongoOperations;
import org.springframework.data.mongodb.core.mapping.DBRef;
import org.springframework.data.mongodb.core.mapping.DocumentReference;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

/**
 * The documents of the application. Values are removed by multi-document updates, without a
 * transaction: a failure may leave some cleanups applied, and the caller runs them again.
 */
public final class MongoSubjectRecordStore implements SubjectRecordStore {

    private final MongoOperations mongo;
    private final Supplier<? extends Collection<Class<?>>> documentTypes;

    /** @param documentTypes every class stored in its own collection, read at each call */
    public MongoSubjectRecordStore(MongoOperations mongo, Supplier<? extends Collection<Class<?>>> documentTypes) {
        this.mongo = Objects.requireNonNull(mongo);
        this.documentTypes = Objects.requireNonNull(documentTypes);
    }

    @Override
    public Set<Class<?>> storedTypes() {
        return Set.copyOf(documentTypes.get());
    }

    @Override
    public boolean storesInline(Field nested) {
        return !nested.isAnnotationPresent(DBRef.class) && !nested.isAnnotationPresent(DocumentReference.class);
    }

    // A database reference only stores an identifier: a query cannot follow it to the owner.
    @Override
    public boolean followsReferences() {
        return false;
    }

    @Override
    public boolean apply(List<RecordCleanup> cleanups) {
        try {
            return cleanups.stream()
                    .map(this::apply)
                    .reduce(true, Boolean::logicalAnd);
        } catch (DataAccessException | MongoException e) {
            // The cause is dropped: database messages often quote the subject identifier.
            throw new StorageException("Cannot clean the documents of an erased subject: " + e.getClass().getSimpleName());
        }
    }

    /** @return false if held values remain */
    private boolean apply(RecordCleanup cleanup) {
        if (!cleanup.clear().isEmpty()) {
            Update update = new Update();
            cleanup.clear().forEach(update::unset);
            mongo.updateMulti(belongingTo(cleanup.owner()), update, cleanup.type());
        }
        return cleanup.held().isEmpty()
                || !mongo.exists(belongingTo(cleanup.owner(), anyPresent(cleanup.held())), cleanup.type());
    }

    private static Query belongingTo(Map<String, Object> owner, Criteria... further) {
        Criteria[] conditions = Stream.concat(
                        owner.entrySet().stream()
                                .map(entry -> Criteria.where(entry.getKey()).is(entry.getValue())),
                        Stream.of(further))
                .toArray(Criteria[]::new);
        return new Query(new Criteria().andOperator(conditions));
    }

    private static Criteria anyPresent(List<String> paths) {
        return new Criteria().orOperator(paths.stream()
                .map(path -> Criteria.where(path).ne(null))
                .toList());
    }
}
