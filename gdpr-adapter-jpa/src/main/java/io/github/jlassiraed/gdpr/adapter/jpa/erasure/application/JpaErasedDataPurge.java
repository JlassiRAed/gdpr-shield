package io.github.jlassiraed.gdpr.adapter.jpa.erasure.application;

import io.github.jlassiraed.gdpr.core.erasure.port.out.ErasedDataPurge;
import io.github.jlassiraed.gdpr.core.protection.domain.ErasableMapping;
import io.github.jlassiraed.gdpr.core.retention.port.out.RetentionHold;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.metamodel.EntityType;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Sets to null the encrypted values of an erased subject. No row is deleted, and the other columns
 * are left as they are.
 *
 * <p>The rows of the subject are found through {@code @DataSubjectId} and {@code @BelongsToSubject}.
 * The purge fails, and changes nothing, if some encrypted values cannot be reached that way or a
 * column refuses null. The persistence unit must be resource-local.
 */
public final class JpaErasedDataPurge implements ErasedDataPurge {

    private final EntityManagerFactory entityManagerFactory;
    private final List<RetentionHold> holds;

    public JpaErasedDataPurge(EntityManagerFactory entityManagerFactory, List<RetentionHold> holds) {
        this.entityManagerFactory = Objects.requireNonNull(entityManagerFactory);
        this.holds = List.copyOf(holds);
    }

    @Override
    public boolean purge(SubjectId subjectId) {
        Set<EntityType<?>> entities = entityManagerFactory.getMetamodel().getEntities();
        Set<Class<?>> entityClasses = entities.stream()
                .map(EntityType::getJavaType)
                .collect(Collectors.toSet());
        return Transactions.inTransaction(entityManagerFactory, "Cannot purge the erased data", em -> entities
                .stream()
                .map(entity -> purge(em, entity, entityClasses, subjectId))
                .reduce(true, Boolean::logicalAnd));
    }

    /** @return false if held values remain */
    private boolean purge(
            EntityManager em, EntityType<?> entity, Set<Class<?>> entityClasses, SubjectId subjectId) {
        Class<?> type = entity.getJavaType();
        return ErasableMapping
                .of(type, field -> field.getType().isAnnotationPresent(Embeddable.class), entityClasses::contains)
                .map(mapping -> mapping.owner().criteriaFor(subjectId)
                        .map(criteria -> clear(
                                new SubjectRows(em, entity.getName(), criteria),
                                mapping.select(field -> isHeld(subjectId, type, field))))
                        .orElse(true))
                .orElse(true);
    }

    private static boolean clear(SubjectRows rows, ErasableMapping.Selection selection) {
        if (!selection.clearable().isEmpty()) {
            rows.setToNull(selection.clearable());
        }
        return selection.held().isEmpty() || !rows.holdAnyValue(selection.held());
    }

    private boolean isHeld(SubjectId subjectId, Class<?> type, String field) {
        return holds.stream()
                .anyMatch(hold -> hold.holds(subjectId, type, field));
    }
}
