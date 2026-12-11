package io.github.jlassiraed.gdpr.adapter.jpa.erasure.application;

import io.github.jlassiraed.gdpr.core.StorageException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.PersistenceException;
import java.util.function.Function;

/** Runs work in a resource-local transaction of its own. */
final class Transactions {

    private Transactions() {}

    /** @param failure what could not be done, for the message of the {@link StorageException} */
    static <T> T inTransaction(EntityManagerFactory factory, String failure, Function<EntityManager, T> work) {
        try (EntityManager em = factory.createEntityManager()) {
            EntityTransaction transaction = em.getTransaction();
            transaction.begin();
            try {
                T result = work.apply(em);
                transaction.commit();
                return result;
            } finally {
                if (transaction.isActive()) {
                    transaction.rollback();
                }
            }
        } catch (PersistenceException e) {
            // The cause is dropped: database messages often quote the subject identifier.
            throw new StorageException(failure + ": " + e.getClass().getSimpleName());
        }
    }
}
