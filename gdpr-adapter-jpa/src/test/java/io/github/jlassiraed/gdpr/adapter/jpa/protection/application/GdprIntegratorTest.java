package io.github.jlassiraed.gdpr.adapter.jpa.protection.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import io.github.jlassiraed.gdpr.adapter.jpa.TestDatabase;
import io.github.jlassiraed.gdpr.adapter.jpa.key.application.JpaSubjectKeyRepository;
import io.github.jlassiraed.gdpr.adapter.jpa.key.domain.SubjectKeyEntity;
import io.github.jlassiraed.gdpr.core.key.application.EnvelopeSubjectCipher;
import io.github.jlassiraed.gdpr.core.key.domain.SubjectErasedException;
import io.github.jlassiraed.gdpr.core.protection.application.DefaultGdpr;
import io.github.jlassiraed.gdpr.core.protection.domain.PersonalData;
import io.github.jlassiraed.gdpr.core.protection.port.in.Gdpr;
import io.github.jlassiraed.gdpr.core.subject.domain.DataSubjectId;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import io.github.jlassiraed.gdpr.crypto.cipher.application.AesGcmCipherEngine;
import io.github.jlassiraed.gdpr.provider.local.erasure.application.InMemoryErasureRepository;
import io.github.jlassiraed.gdpr.provider.local.key.application.LocalKeyManagementProvider;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.function.Consumer;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class GdprIntegratorTest {

    @Entity
    @Table(name = "customer")
    @DataSubjectId("id")
    static class Customer {
        @Id Long id;
        @PersonalData @Column(length = 512) String email;
        String country;

        protected Customer() {
        }

        Customer(long id, String email, String country) {
            this.id = id;
            this.email = email;
            this.country = country;
        }
    }

    @Entity
    static class Country {
        @Id String code;
        String name;

        protected Country() {
        }

        Country(String code, String name) {
            this.code = code;
            this.name = name;
        }
    }

    private Gdpr gdpr;
    private EntityManagerFactory entityManagerFactory;

    @BeforeEach
    void startDatabase() {
        entityManagerFactory = TestDatabase.create(
                GdprIntegrator.provider(() -> gdpr), SubjectKeyEntity.class, Customer.class, Country.class);
        gdpr = DefaultGdpr.builder(new EnvelopeSubjectCipher(
                        new AesGcmCipherEngine(),
                        new LocalKeyManagementProvider(new byte[32]),
                        new JpaSubjectKeyRepository(entityManagerFactory)),
                        new InMemoryErasureRepository())
                .build();
    }

    @AfterEach
    void stopDatabase() {
        entityManagerFactory.close();
    }

    @Test
    void storesEncryptedValuesAndKeepsClearOnesInTheEntity() {
        Customer customer = new Customer(1, "jane@example.com", "FR");

        inTransaction(em -> em.persist(customer));

        assertThat(storedEmail(1)).startsWith("gdpr:").doesNotContain("jane");
        assertThat(customer.email).isEqualTo("jane@example.com");
    }

    @Test
    void readsClearValues() {
        inTransaction(em -> em.persist(new Customer(1, "jane@example.com", "FR")));

        inTransaction(em -> assertThat(em.find(Customer.class, 1L).email).isEqualTo("jane@example.com"));
    }

    @Test
    void encryptsAModifiedValue() {
        inTransaction(em -> em.persist(new Customer(1, "jane@example.com", "FR")));

        inTransaction(em -> em.find(Customer.class, 1L).email = "jane@work.example");

        assertThat(storedEmail(1)).startsWith("gdpr:").doesNotContain("jane");
        inTransaction(em -> assertThat(em.find(Customer.class, 1L).email).isEqualTo("jane@work.example"));
    }

    @Test
    void doesNotUpdateAnUnchangedEntity() {
        inTransaction(em -> em.persist(new Customer(1, "jane@example.com", "FR")));
        long updatesBefore = statistics().getEntityUpdateCount();

        inTransaction(em -> em.find(Customer.class, 1L));
        inTransaction(em -> {
            Customer customer = em.find(Customer.class, 1L);
            em.flush();
            em.flush();
            assertThat(customer.email).isEqualTo("jane@example.com");
        });

        assertThat(statistics().getEntityUpdateCount()).isEqualTo(updatesBefore);
    }

    @Test
    void updatesOnceWhenAnotherFieldChanges() {
        inTransaction(em -> em.persist(new Customer(1, "jane@example.com", "FR")));
        long updatesBefore = statistics().getEntityUpdateCount();

        inTransaction(em -> {
            em.find(Customer.class, 1L).country = "DE";
            em.flush();
            em.flush();
        });

        assertThat(statistics().getEntityUpdateCount()).isEqualTo(updatesBefore + 1);
        inTransaction(em -> assertThat(em.find(Customer.class, 1L).email).isEqualTo("jane@example.com"));
    }

    @Test
    void makesTheDataUnreadableOnceTheSubjectIsForgotten() {
        inTransaction(em -> em.persist(new Customer(1, "jane@example.com", "FR")));

        gdpr.forget(SubjectId.of("1"));

        assertThatThrownBy(() -> inTransaction(em -> em.find(Customer.class, 1L)))
                .isInstanceOf(SubjectErasedException.class);
    }

    @Test
    void leavesOtherEntitiesAlone() {
        inTransaction(em -> em.persist(new Country("FR", "France")));

        inTransaction(em -> assertThat(em.find(Country.class, "FR").name).isEqualTo("France"));
    }

    private void inTransaction(Consumer<EntityManager> work) {
        try (EntityManager em = entityManagerFactory.createEntityManager()) {
            em.getTransaction().begin();
            work.accept(em);
            em.getTransaction().commit();
        }
    }

    private String storedEmail(long id) {
        try (EntityManager em = entityManagerFactory.createEntityManager()) {
            return (String) em.createNativeQuery("select email from customer where id = :id")
                    .setParameter("id", id)
                    .getSingleResult();
        }
    }

    private org.hibernate.stat.Statistics statistics() {
        return entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
    }
}
