package io.github.jlassiraed.gdpr.adapter.jpa.erasure.application;

import io.github.jlassiraed.gdpr.core.StorageException;
import io.github.jlassiraed.gdpr.core.erasure.port.out.ErasureStep;
import io.github.jlassiraed.gdpr.core.protection.domain.FingerprintMapping;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.PersistenceException;
import jakarta.persistence.Query;
import jakarta.persistence.metamodel.EntityType;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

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
        try (EntityManager em = entityManagerFactory.createEntityManager()) {
            EntityTransaction transaction = em.getTransaction();
            transaction.begin();
            try {
                entityManagerFactory.getMetamodel().getEntities()
                        .forEach(entity -> erase(em, entity, subjectId));
                transaction.commit();
            } finally {
                if (transaction.isActive()) {
                    transaction.rollback();
                }
            }
        } catch (PersistenceException e) {
            // The cause is dropped: database messages often quote the subject identifier.
            throw new StorageException("Cannot remove the fingerprints: " + e.getClass().getSimpleName());
        }
    }

    private static void erase(EntityManager em, EntityType<?> entity, SubjectId subjectId) {
        FingerprintMapping
                .of(entity.getJavaType(), field -> field.getType().isAnnotationPresent(Embeddable.class))
                .ifPresent(mapping -> mapping.criteriaFor(subjectId)
                        .ifPresent(criteria -> update(em, entity.getName(), mapping.fingerprintPaths(), criteria)));
    }

    private static void update(
            EntityManager em, String entity, List<String> fingerprints, Map<String, Object> criteria) {
        List<String> paths = List.copyOf(criteria.keySet());
        String assignments = fingerprints.stream()
                .map(path -> "e." + path + " = null")
                .collect(Collectors.joining(", "));
        String conditions = IntStream.range(0, paths.size())
                .mapToObj(i -> "e." + paths.get(i) + " = ?" + (i + 1))
                .collect(Collectors.joining(" and "));
        Query query = em.createQuery("update " + entity + " e set " + assignments + " where " + conditions);
        IntStream.range(0, paths.size())
                .forEach(i -> query.setParameter(i + 1, criteria.get(paths.get(i))));
        query.executeUpdate();
    }
}
