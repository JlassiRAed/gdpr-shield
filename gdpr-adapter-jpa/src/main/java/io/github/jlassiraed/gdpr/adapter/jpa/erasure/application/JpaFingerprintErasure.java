package io.github.jlassiraed.gdpr.adapter.jpa.erasure.application;

import io.github.jlassiraed.gdpr.core.erasure.port.out.ErasureStep;
import io.github.jlassiraed.gdpr.core.protection.domain.FingerprintMapping;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.metamodel.EntityType;
import java.util.Objects;

/**
 * Removes the search fingerprints of an erased subject, which destroying the key leaves behind.
 *
 * <p>The rows of the subject are found through {@code @DataSubjectId} and {@code @BelongsToSubject}.
 * An entity with fingerprints and neither annotation makes the step fail, so that the erasure is
 * never reported complete while fingerprints may remain. Applications resolving owners otherwise
 * must write their own step. The persistence unit must be resource-local.
 */
public final class JpaFingerprintErasure implements ErasureStep {

    private final EntityManagerFactory entityManagerFactory;

    public JpaFingerprintErasure(EntityManagerFactory entityManagerFactory) {
        this.entityManagerFactory = Objects.requireNonNull(entityManagerFactory);
    }

    @Override
    public String name() {
        return "jpa-fingerprints";
    }

    @Override
    public void erase(SubjectId subjectId) {
        Transactions.inTransaction(entityManagerFactory, "Cannot remove the fingerprints", em -> {
            entityManagerFactory.getMetamodel().getEntities()
                    .forEach(entity -> erase(em, entity, subjectId));
            return null;
        });
    }

    private static void erase(EntityManager em, EntityType<?> entity, SubjectId subjectId) {
        FingerprintMapping
                .of(entity.getJavaType(), field -> field.getType().isAnnotationPresent(Embeddable.class))
                .ifPresent(mapping -> mapping.owner().criteriaFor(subjectId)
                        .ifPresent(criteria -> new SubjectRows(em, entity.getName(), criteria)
                                .setToNull(mapping.fingerprintPaths())));
    }
}
