package io.github.jlassiraed.gdpr.adapter.jpa.erasure.application;

import io.github.jlassiraed.gdpr.adapter.jpa.erasure.domain.ErasureEntity;
import io.github.jlassiraed.gdpr.core.StorageException;
import io.github.jlassiraed.gdpr.core.erasure.domain.ErasureRecord;
import io.github.jlassiraed.gdpr.core.erasure.domain.ErasureStatus;
import io.github.jlassiraed.gdpr.core.erasure.port.out.ErasureRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.PersistenceException;
import java.util.List;
import java.util.function.Function;

/** Keeps the erasure records in the table {@code gdpr_erasure}, each call in its own transaction. */
public final class JpaErasureRepository implements ErasureRepository {

    private final EntityManagerFactory entityManagerFactory;

    public JpaErasureRepository(EntityManagerFactory entityManagerFactory) {
        this.entityManagerFactory = entityManagerFactory;
    }

    @Override
    public void save(ErasureRecord record) {
        inTransaction(em -> em.merge(ErasureEntity.of(record)));
    }

    @Override
    public List<ErasureRecord> findUnfinished() {
        return inTransaction(em -> em.createQuery(
                        "select e from ErasureEntity e where e.status <> :completed order by e.requestedAt",
                        ErasureEntity.class)
                .setParameter("completed", ErasureStatus.COMPLETED)
                .getResultStream()
                .map(ErasureEntity::toRecord)
                .toList());
    }

    private <T> T inTransaction(Function<EntityManager, T> work) {
        try (EntityManager em = entityManagerFactory.createEntityManager()) {
            EntityTransaction transaction = em.getTransaction();
            transaction.begin();
            try {
                T result = work.apply(em);
                transaction.commit();
                return result;
            } catch (RuntimeException e) {
                if (transaction.isActive()) {
                    transaction.rollback();
                }
                throw e;
            }
        } catch (PersistenceException e) {
            // The cause is dropped: database messages often quote the subject identifier.
            throw new StorageException("Cannot access the erasure records: " + e.getClass().getSimpleName());
        }
    }
}
