package io.github.jlassiraed.gdpr.adapter.mongodb.erasure.application;

import io.github.jlassiraed.gdpr.adapter.mongodb.TestMongo;
import io.github.jlassiraed.gdpr.core.erasure.port.out.SubjectRecordStore;
import io.github.jlassiraed.gdpr.core.erasure.port.out.SubjectRecordStoreContract;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.springframework.data.mongodb.core.MongoTemplate;

class MongoSubjectRecordStoreTest extends SubjectRecordStoreContract {

    static class Note {
        String id;
        String owner;
        String tenant;
        String secret;
        String kept;

        Note() {
        }

        Note(String owner, String tenant) {
            this.id = owner + "/" + tenant;
            this.owner = owner;
            this.tenant = tenant;
            this.secret = "s";
            this.kept = "k";
        }
    }

    private final TestMongo mongo = new TestMongo();
    private final MongoTemplate template = new MongoTemplate(mongo.client(), "test");

    @Override
    protected SubjectRecordStore newStore() {
        Stream.of(new Note("1", "acme"), new Note("1", "other"), new Note("2", "acme")).forEach(template::insert);
        return new MongoSubjectRecordStore(template, () -> List.of(Note.class));
    }

    @Override
    protected Class<?> recordType() {
        return Note.class;
    }

    @Override
    protected String read(String owner, String tenant, String field) {
        Note note = template.findById(owner + "/" + tenant, Note.class);
        return field.equals("secret") ? note.secret : note.kept;
    }

    @AfterEach
    void stopServer() {
        mongo.close();
    }
}
