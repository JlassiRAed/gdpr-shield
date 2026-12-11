package io.github.jlassiraed.gdpr.adapter.mongodb.erasure.application;

import com.mongodb.MongoException;
import io.github.jlassiraed.gdpr.core.StorageException;
import java.util.Arrays;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Stream;
import org.springframework.dao.DataAccessException;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;

/** What the erasure and the purge share to reach the documents of a subject. */
final class SubjectDocuments {

    private SubjectDocuments() {}

    /** @param criteria the values of the owner fields, by path */
    static Query belongingTo(Map<String, Object> criteria, Criteria... further) {
        Criteria[] conditions = Stream.concat(
                        criteria.entrySet().stream()
                                .map(entry -> Criteria.where(entry.getKey()).is(entry.getValue())),
                        Arrays.stream(further))
                .toArray(Criteria[]::new);
        return new Query(new Criteria().andOperator(conditions));
    }

    static <T> T translatingErrors(String failure, Supplier<T> work) {
        try {
            return work.get();
        } catch (DataAccessException | MongoException e) {
            // The cause is dropped: database messages often quote the subject identifier.
            throw new StorageException(failure + ": " + e.getClass().getSimpleName());
        }
    }
}
