package io.github.jlassiraed.gdpr.adapter.jpa.erasure.application;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.jlassiraed.gdpr.adapter.jpa.TestDatabase;
import io.github.jlassiraed.gdpr.core.erasure.application.ErasedValuesPurge;
import io.github.jlassiraed.gdpr.core.protection.domain.PersonalData;
import io.github.jlassiraed.gdpr.core.retention.port.out.RetentionHold;
import io.github.jlassiraed.gdpr.core.subject.domain.BelongsToSubject;
import io.github.jlassiraed.gdpr.core.subject.domain.DataSubjectId;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import java.util.List;
import java.util.function.Consumer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class JpaErasedDataPurgeTest {

    @Entity(name = "Customer")
    @DataSubjectId("id")
    static class Customer {
        @Id Long id;
        @PersonalData String email = "gdpr:email";
        String country = "FR";

        protected Customer() {
        }

        Customer(long id) {
            this.id = id;
        }
    }

    @Entity(name = "Delivery")
    static class Delivery {
        @Id Long id;
        @ManyToOne @BelongsToSubject Customer customer;
        @PersonalData String street = "gdpr:street";

        protected Delivery() {
        }

        Delivery(long id, Customer customer) {
            this.id = id;
            this.customer = customer;
        }
    }

    private EntityManagerFactory entityManagerFactory;

    @BeforeEach
    void startDatabase() {
        entityManagerFactory = TestDatabase.create(null, Customer.class, Delivery.class);
        inTransaction(em -> {
            Customer first = new Customer(1);
            Customer second = new Customer(2);
            em.persist(first);
            em.persist(second);
            em.persist(new Delivery(10, first));
            em.persist(new Delivery(20, second));
        });
    }

    @AfterEach
    void stopDatabase() {
        entityManagerFactory.close();
    }

    @Test
    void clearsOnlyTheEncryptedValuesOfTheSubject() {
        assertThat(purge()).isTrue();

        inTransaction(em -> {
            assertThat(em.find(Customer.class, 1L).email).isNull();
            assertThat(em.find(Customer.class, 1L).country).isEqualTo("FR");
            assertThat(em.find(Delivery.class, 10L).street).isNull();
            assertThat(em.find(Customer.class, 2L).email).isNotNull();
            assertThat(em.find(Delivery.class, 20L).street).isNotNull();
        });
    }

    @Test
    void keepsTheHeldValues() {
        assertThat(purge((subject, type, field) -> field.equals("street"))).isFalse();

        inTransaction(em -> {
            assertThat(em.find(Customer.class, 1L).email).isNull();
            assertThat(em.find(Delivery.class, 10L).street).isNotNull();
        });
    }

    private boolean purge(RetentionHold... holds) {
        return new ErasedValuesPurge(new JpaSubjectRecordStore(entityManagerFactory), List.of(holds))
                .purge(SubjectId.of("1"));
    }

    private void inTransaction(Consumer<EntityManager> work) {
        try (EntityManager em = entityManagerFactory.createEntityManager()) {
            em.getTransaction().begin();
            work.accept(em);
            em.getTransaction().commit();
        }
    }
}
