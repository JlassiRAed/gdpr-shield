package io.github.jlassiraed.gdpr.adapter.jpa.protection.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.jlassiraed.gdpr.adapter.jpa.subject.application.HibernateReferenceAccess;
import io.github.jlassiraed.gdpr.core.subject.application.AnnotationDataSubjectResolver;
import io.github.jlassiraed.gdpr.adapter.jpa.TestDatabase;
import io.github.jlassiraed.gdpr.core.key.application.EnvelopeSubjectCipher;
import io.github.jlassiraed.gdpr.core.protection.application.DefaultGdpr;
import io.github.jlassiraed.gdpr.core.protection.domain.InvalidMappingException;
import io.github.jlassiraed.gdpr.core.protection.domain.PersonalData;
import io.github.jlassiraed.gdpr.core.protection.domain.ProtectNested;
import io.github.jlassiraed.gdpr.core.protection.port.in.Gdpr;
import io.github.jlassiraed.gdpr.core.subject.domain.BelongsToSubject;
import io.github.jlassiraed.gdpr.core.subject.domain.DataSubjectId;
import io.github.jlassiraed.gdpr.crypto.cipher.application.AesGcmCipherEngine;
import io.github.jlassiraed.gdpr.provider.local.erasure.application.InMemoryErasureRepository;
import io.github.jlassiraed.gdpr.provider.local.key.application.InMemorySubjectKeyRepository;
import io.github.jlassiraed.gdpr.provider.local.key.application.LocalKeyManagementProvider;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;

class GdprMappingsTest {

    @Embeddable
    static class Contact {
        @PersonalData
        @Column(length = 512)
        String phone;
    }

    @Entity(name = "Person")
    @DataSubjectId("id")
    static class Person {
        @Id
        Long id;

        @Embedded
        @ProtectNested
        Contact contact = new Contact();
    }

    @Entity(name = "Forgetful")
    @DataSubjectId("id")
    static class Forgetful {
        @Id
        Long id;

        @Embedded
        Contact contact = new Contact();
    }

    @Entity(name = "Collector")
    @DataSubjectId("id")
    static class Collector {
        @Id
        Long id;

        @ElementCollection
        @ProtectNested
        List<Contact> contacts = new ArrayList<>();
    }

    @Entity(name = "Letter")
    static class Letter {
        @Id
        Long id;

        @ManyToOne(fetch = FetchType.LAZY)
        @BelongsToSubject
        Person recipient;

        @PersonalData
        @Column(length = 512)
        String body;
    }

    private final Gdpr gdpr = DefaultGdpr.builder(new EnvelopeSubjectCipher(
                    new AesGcmCipherEngine(),
                    new LocalKeyManagementProvider(new byte[32]),
                    new InMemorySubjectKeyRepository()),
                    new InMemoryErasureRepository())
            .subjectResolver(new AnnotationDataSubjectResolver(new HibernateReferenceAccess()))
            .build();

    @Test
    void protectsEmbeddedValuesAndKeepsThemClearInMemory() {
        try (EntityManagerFactory factory = database(Person.class)) {
            Person person = new Person();
            person.id = 1L;
            person.contact.phone = "0100000000";

            inTransaction(factory, em -> em.persist(person));

            assertThat(person.contact.phone).isEqualTo("0100000000");
            assertThat(stored(factory, "select phone from Person")).startsWith("gdpr:");
            inTransaction(factory, em -> assertThat(em.find(Person.class, 1L).contact.phone)
                    .isEqualTo("0100000000"));

            inTransaction(factory, em -> em.find(Person.class, 1L).contact.phone = "0200000000");
            assertThat(stored(factory, "select phone from Person")).startsWith("gdpr:");
        }
    }

    @Test
    void protectsTheDataOfALazyOwner() {
        try (EntityManagerFactory factory = database(Person.class, Letter.class)) {
            inTransaction(factory, em -> {
                Person person = new Person();
                person.id = 7L;
                em.persist(person);
            });

            inTransaction(factory, em -> {
                Letter letter = new Letter();
                letter.id = 1L;
                letter.recipient = em.getReference(Person.class, 7L);
                letter.body = "hello";
                em.persist(letter);
            });

            assertThat(stored(factory, "select body from Letter")).startsWith("gdpr:");
            inTransaction(factory, em -> assertThat(em.find(Letter.class, 1L).body).isEqualTo("hello"));
        }
    }

    @Test
    void refusesToStartRatherThanStoreEmbeddedDataInClear() {
        assertThatThrownBy(() -> database(Forgetful.class))
                .hasRootCauseInstanceOf(InvalidMappingException.class);
        assertThatThrownBy(() -> database(Collector.class))
                .hasRootCauseInstanceOf(InvalidMappingException.class);
    }

    private EntityManagerFactory database(Class<?>... entities) {
        return TestDatabase.create(GdprIntegrator.provider(() -> gdpr), entities);
    }

    private static void inTransaction(EntityManagerFactory factory, Consumer<EntityManager> work) {
        try (EntityManager em = factory.createEntityManager()) {
            em.getTransaction().begin();
            work.accept(em);
            em.getTransaction().commit();
        }
    }

    private static String stored(EntityManagerFactory factory, String sql) {
        try (EntityManager em = factory.createEntityManager()) {
            return (String) em.createNativeQuery(sql).getSingleResult();
        }
    }
}
