package io.github.jlassiraed.gdpr.adapter.jpa.erasure.application;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.jlassiraed.gdpr.adapter.jpa.TestDatabase;
import io.github.jlassiraed.gdpr.core.erasure.application.FingerprintErasure;
import io.github.jlassiraed.gdpr.core.protection.domain.PersonalData;
import io.github.jlassiraed.gdpr.core.subject.domain.BelongsToSubject;
import io.github.jlassiraed.gdpr.core.subject.domain.DataSubjectId;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import java.util.function.Consumer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class JpaFingerprintErasureTest {

    @Entity(name = "Account")
    @DataSubjectId(value = "id", tenant = "tenant")
    static class Account {
        @Id Long id;
        String tenant;
        @PersonalData(indexedIn = "emailIndex") String email;
        String emailIndex;

        protected Account() {
        }

        Account(long id, String tenant) {
            this.id = id;
            this.tenant = tenant;
            this.emailIndex = "fingerprint";
        }
    }

    @Entity(name = "Address")
    static class Address {
        @Id Long id;
        @ManyToOne @BelongsToSubject Account account;
        @PersonalData(indexedIn = "streetIndex") String street;
        String streetIndex;

        protected Address() {
        }

        Address(long id, Account account) {
            this.id = id;
            this.account = account;
            this.streetIndex = "fingerprint";
        }
    }

    private EntityManagerFactory entityManagerFactory;

    @BeforeEach
    void startDatabase() {
        entityManagerFactory = TestDatabase.create(null, Account.class, Address.class);
        inTransaction(em -> {
            Account first = new Account(1, "acme");
            Account second = new Account(2, "acme");
            em.persist(first);
            em.persist(second);
            em.persist(new Address(10, first));
            em.persist(new Address(20, second));
        });
    }

    @AfterEach
    void stopDatabase() {
        entityManagerFactory.close();
    }

    @Test
    void removesOnlyTheFingerprintsOfTheSubject() {
        erasure().erase(SubjectId.of("1").inTenant("acme"));

        inTransaction(em -> {
            assertThat(em.find(Account.class, 1L).emailIndex).isNull();
            assertThat(em.find(Address.class, 10L).streetIndex).isNull();
            assertThat(em.find(Account.class, 2L).emailIndex).isNotNull();
            assertThat(em.find(Address.class, 20L).streetIndex).isNotNull();
        });
    }

    @Test
    void leavesAnotherTenantAlone() {
        erasure().erase(SubjectId.of("1").inTenant("other"));

        inTransaction(em -> assertThat(em.find(Account.class, 1L).emailIndex).isNotNull());
    }

    private FingerprintErasure erasure() {
        return new FingerprintErasure("jpa-fingerprints", new JpaSubjectRecordStore(entityManagerFactory));
    }

    private void inTransaction(Consumer<EntityManager> work) {
        try (EntityManager em = entityManagerFactory.createEntityManager()) {
            em.getTransaction().begin();
            work.accept(em);
            em.getTransaction().commit();
        }
    }
}
