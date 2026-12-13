package io.github.jlassiraed.gdpr.adapter.mongodb.erasure.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.jlassiraed.gdpr.adapter.mongodb.TestMongo;
import io.github.jlassiraed.gdpr.core.erasure.application.ErasedValuesPurge;
import io.github.jlassiraed.gdpr.core.protection.domain.InvalidMappingException;
import io.github.jlassiraed.gdpr.core.protection.domain.PersonalData;
import io.github.jlassiraed.gdpr.core.protection.domain.ProtectNested;
import io.github.jlassiraed.gdpr.core.retention.port.out.RetentionHold;
import io.github.jlassiraed.gdpr.core.subject.domain.DataSubjectId;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.core.MongoTemplate;

class MongoErasedDataPurgeTest {

    static class Contact {
        @PersonalData
        String phone = "gdpr:phone";
    }

    @DataSubjectId("id")
    static class Member {
        String id;

        @PersonalData
        String email = "gdpr:email";

        String country = "FR";

        @ProtectNested
        Contact contact = new Contact();

        Member() {
        }

        Member(String id) {
            this.id = id;
        }
    }

    @DataSubjectId("id")
    static class Directory {
        String id;

        @ProtectNested
        List<Contact> contacts;
    }

    private final TestMongo mongo = new TestMongo();
    private final MongoTemplate template = new MongoTemplate(mongo.client(), "test");

    @AfterEach
    void stopServer() {
        mongo.close();
    }

    @Test
    void clearsOnlyTheEncryptedValuesOfTheSubject() {
        template.save(new Member("1"));
        template.save(new Member("2"));

        assertThat(purge(Member.class)).isTrue();

        assertThat(template.getDb().getCollection("member").find().first())
                .doesNotContainKey("email")
                .containsEntry("country", "FR");
        assertThat(template.findById("2", Member.class).contact.phone).isNotNull();
    }

    @Test
    void keepsTheHeldValues() {
        template.save(new Member("1"));

        assertThat(purge(Member.class, (subject, type, field) -> field.equals("contact.phone"))).isFalse();

        assertThat(template.getDb().getCollection("member").find().first())
                .doesNotContainKey("email")
                .containsKey("contact");
    }

    @Test
    void failsOnValuesItCannotReach() {
        assertThatThrownBy(() -> purge(Directory.class)).isInstanceOf(InvalidMappingException.class);
    }

    private boolean purge(Class<?> type, RetentionHold... holds) {
        return new ErasedValuesPurge(new MongoSubjectRecordStore(template, () -> List.of(type)), List.of(holds))
                .purge(SubjectId.of("1"));
    }
}
