package io.github.jlassiraed.gdpr.adapter.jpa.erasure.application;

import io.github.jlassiraed.gdpr.adapter.jpa.TestDatabase;
import io.github.jlassiraed.gdpr.core.erasure.port.out.SubjectRecordStore;
import io.github.jlassiraed.gdpr.core.erasure.port.out.SubjectRecordStoreContract;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Id;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;

class JpaSubjectRecordStoreTest extends SubjectRecordStoreContract {

    @Entity(name = "Note")
    static class Note {
        @Id String id;
        String owner;
        String tenant;
        String secret;
        String kept;

        protected Note() {
        }

        Note(String owner, String tenant) {
            this.id = owner + "/" + tenant;
            this.owner = owner;
            this.tenant = tenant;
            this.secret = "s";
            this.kept = "k";
        }
    }

    private EntityManagerFactory entityManagerFactory;

    @Override
    protected SubjectRecordStore newStore() {
        entityManagerFactory = TestDatabase.create(null, Note.class);
        try (EntityManager em = entityManagerFactory.createEntityManager()) {
            em.getTransaction().begin();
            Stream.of(new Note("1", "acme"), new Note("1", "other"), new Note("2", "acme")).forEach(em::persist);
            em.getTransaction().commit();
        }
        return new JpaSubjectRecordStore(entityManagerFactory);
    }

    @Override
    protected Class<?> recordType() {
        return Note.class;
    }

    @Override
    protected String read(String owner, String tenant, String field) {
        try (EntityManager em = entityManagerFactory.createEntityManager()) {
            Note note = em.find(Note.class, owner + "/" + tenant);
            return field.equals("secret") ? note.secret : note.kept;
        }
    }

    @AfterEach
    void closeDatabase() {
        entityManagerFactory.close();
    }
}
