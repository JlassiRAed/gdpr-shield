package io.github.jlassiraed.gdpr.adapter.jpa.key.application;

import io.github.jlassiraed.gdpr.adapter.jpa.key.domain.SubjectKeyEntity;
import io.github.jlassiraed.gdpr.core.KeyManagementException;
import io.github.jlassiraed.gdpr.core.key.domain.SubjectErasedException;
import io.github.jlassiraed.gdpr.core.key.domain.WrappedKey;
import io.github.jlassiraed.gdpr.core.key.port.out.RotatableKeyRepository;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.PersistenceException;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Stores the keys in the table {@code gdpr_subject_key}. Every call runs in its own transaction,
 * on its own connection, so that a key is committed even if the caller's transaction rolls back
 * later, and never left half written. The persistence unit must be resource-local.
 */
public final class JpaSubjectKeyRepository implements RotatableKeyRepository {

    private final EntityManagerFactory entityManagerFactory;

    public JpaSubjectKeyRepository(EntityManagerFactory entityManagerFactory) {
        this.entityManagerFactory = entityManagerFactory;
    }

    @Override
    public Optional<WrappedKey> find(SubjectId subjectId) {
        return inTransaction(em -> {
            SubjectKeyEntity row = em.find(SubjectKeyEntity.class, SubjectKeyEntity.Id.of(subjectId));
            if (row != null && row.isErased()) {
                throw new SubjectErasedException();
            }
            return Optional.ofNullable(row).flatMap(SubjectKeyEntity::key);
        });
    }

    @Override
    public WrappedKey saveIfAbsent(SubjectId subjectId, WrappedKey candidate) {
        Optional<WrappedKey> existing = find(subjectId);
        if (existing.isPresent()) {
            return existing.get();
        }
        try {
            runInTransaction(em -> em.persist(SubjectKeyEntity.withKey(subjectId, candidate)));
            return candidate;
        } catch (KeyManagementException insertFailed) {
            // The primary key arbitrates concurrent callers: the loser reads the winner's key.
            return find(subjectId).orElseThrow(() -> insertFailed);
        }
    }

    @Override
    public void destroy(SubjectId subjectId) {
        try {
            eraseInTransaction(subjectId);
        } catch (KeyManagementException firstAttemptFailed) {
            // A concurrent call may have inserted the row between our read and our insert.
            eraseInTransaction(subjectId);
        }
    }

    @Override
    public List<SubjectId> findSubjectsWithKey(Optional<SubjectId> after, int limit) {
        // Tenants and identifiers are never blank, so empty strings sort before all of them.
        String tenant = after.map(SubjectId::tenant).orElse("");
        String value = after.map(SubjectId::value).orElse("");
        return inTransaction(em -> em.createQuery(
                        "select k from SubjectKeyEntity k where k.erased = false and (k.id.tenant > :tenant"
                                + " or (k.id.tenant = :tenant and k.id.subjectId > :subject))"
                                + " order by k.id.tenant, k.id.subjectId",
                        SubjectKeyEntity.class)
                .setParameter("tenant", tenant)
                .setParameter("subject", value)
                .setMaxResults(limit)
                .getResultStream()
                .map(SubjectKeyEntity::subject)
                .toList());
    }

    @Override
    public boolean replace(SubjectId subjectId, WrappedKey expected, WrappedKey replacement) {
        return inTransaction(em -> em.createQuery(
                        "update SubjectKeyEntity k set k.wrappedKey = :replacement where k.id.tenant = :tenant"
                                + " and k.id.subjectId = :subject and k.erased = false and k.wrappedKey = :expected")
                .setParameter("replacement", replacement.bytes())
                .setParameter("tenant", subjectId.tenant())
                .setParameter("subject", subjectId.value())
                .setParameter("expected", expected.bytes())
                .executeUpdate() > 0);
    }

    private void eraseInTransaction(SubjectId subjectId) {
        runInTransaction(em -> {
            SubjectKeyEntity row = em.find(SubjectKeyEntity.class, SubjectKeyEntity.Id.of(subjectId));
            if (row == null) {
                em.persist(SubjectKeyEntity.tombstone(subjectId));
                return;
            }
            row.erase();
        });
    }

    private void runInTransaction(Consumer<EntityManager> work) {
        inTransaction(em -> {
            work.accept(em);
            return null;
        });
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
            throw new KeyManagementException(
                    "Cannot access the subject keys: " + e.getClass().getSimpleName(), null);
        }
    }
}
