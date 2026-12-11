package io.github.jlassiraed.gdpr.adapter.jpa.erasure.application;

import io.github.jlassiraed.gdpr.adapter.jpa.erasure.domain.ErasureEntity;
import io.github.jlassiraed.gdpr.core.erasure.domain.ErasureRecord;
import io.github.jlassiraed.gdpr.core.erasure.domain.ErasureStatus;
import io.github.jlassiraed.gdpr.core.erasure.port.out.ErasureRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import java.time.Instant;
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

    @Override
    public List<ErasureRecord> findPurgeable(Instant completedBefore) {
        return inTransaction(em -> em.createQuery(
                        "select e from ErasureEntity e where e.status = :completed and e.purgedAt is null"
                                + " and e.updatedAt <= :before order by e.requestedAt",
                        ErasureEntity.class)
                .setParameter("completed", ErasureStatus.COMPLETED)
                .setParameter("before", completedBefore)
                .getResultStream()
                .map(ErasureEntity::toRecord)
                .toList());
    }

    private <T> T inTransaction(Function<EntityManager, T> work) {
        return Transactions.inTransaction(entityManagerFactory, "Cannot access the erasure records", work);
    }
}
