package io.github.jlassiraed.gdpr.adapter.mongodb.erasure.application;

import io.github.jlassiraed.gdpr.core.erasure.port.out.ErasedDataPurge;
import io.github.jlassiraed.gdpr.core.protection.domain.ErasableMapping;
import io.github.jlassiraed.gdpr.core.protection.domain.InvalidMappingException;
import io.github.jlassiraed.gdpr.core.retention.port.out.RetentionHold;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.lang.reflect.Field;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;
import org.springframework.data.mongodb.core.MongoOperations;
import org.springframework.data.mongodb.core.mapping.DBRef;
import org.springframework.data.mongodb.core.mapping.DocumentReference;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Update;

/**
 * Removes the encrypted values of an erased subject. No document is deleted, and the other fields
 * are left as they are.
 *
 * <p>The documents of the subject are found through {@code @DataSubjectId}. The purge fails if some
 * encrypted values cannot be reached that way, such as those of a list of embedded objects.
 */
public final class MongoErasedDataPurge implements ErasedDataPurge {

    private final MongoOperations mongo;
    private final Supplier<? extends Collection<Class<?>>> documentTypes;
    private final List<RetentionHold> holds;

    /** @param documentTypes every class stored in its own collection, read at each purge */
    public MongoErasedDataPurge(
            MongoOperations mongo,
            Supplier<? extends Collection<Class<?>>> documentTypes,
            List<RetentionHold> holds) {
        this.mongo = Objects.requireNonNull(mongo);
        this.documentTypes = Objects.requireNonNull(documentTypes);
        this.holds = List.copyOf(holds);
    }

    @Override
    public boolean purge(SubjectId subjectId) {
        Collection<Class<?>> types = documentTypes.get();
        return SubjectDocuments.translatingErrors("Cannot purge the erased data", () -> types.stream()
                .map(type -> purge(type, types, subjectId))
                .reduce(true, Boolean::logicalAnd));
    }

    /** @return false if held values remain */
    private boolean purge(Class<?> type, Collection<Class<?>> types, SubjectId subjectId) {
        return ErasableMapping.of(type, MongoErasedDataPurge::isEmbedded, types::contains)
                .map(mapping -> {
                    // A database reference only stores an identifier: a query cannot follow it.
                    if (mapping.owner().isOwnedThroughReference()) {
                        throw new InvalidMappingException(
                                "Cannot find the owner of the data held by " + type.getName());
                    }
                    return mapping.owner().criteriaFor(subjectId)
                            .map(criteria -> clear(
                                    type, criteria, mapping.select(field -> isHeld(subjectId, type, field))))
                            .orElse(true);
                })
                .orElse(true);
    }

    private boolean clear(Class<?> type, Map<String, Object> criteria, ErasableMapping.Selection selection) {
        if (!selection.clearable().isEmpty()) {
            Update update = new Update();
            selection.clearable().forEach(update::unset);
            mongo.updateMulti(SubjectDocuments.belongingTo(criteria), update, type);
        }
        return selection.held().isEmpty()
                || !mongo.exists(SubjectDocuments.belongingTo(criteria, anyPresent(selection.held())), type);
    }

    private static Criteria anyPresent(List<String> paths) {
        return new Criteria().orOperator(paths.stream()
                .map(path -> Criteria.where(path).ne(null))
                .toList());
    }

    private boolean isHeld(SubjectId subjectId, Class<?> type, String field) {
        return holds.stream()
                .anyMatch(hold -> hold.holds(subjectId, type, field));
    }

    private static boolean isEmbedded(Field field) {
        return !field.isAnnotationPresent(DBRef.class) && !field.isAnnotationPresent(DocumentReference.class);
    }
}
