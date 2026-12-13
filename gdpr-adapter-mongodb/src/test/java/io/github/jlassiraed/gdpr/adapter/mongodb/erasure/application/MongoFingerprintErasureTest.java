package io.github.jlassiraed.gdpr.adapter.mongodb.erasure.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.jlassiraed.gdpr.adapter.mongodb.TestMongo;
import io.github.jlassiraed.gdpr.core.erasure.application.FingerprintErasure;
import io.github.jlassiraed.gdpr.core.protection.domain.InvalidMappingException;
import io.github.jlassiraed.gdpr.core.protection.domain.PersonalData;
import io.github.jlassiraed.gdpr.core.protection.domain.ProtectNested;
import io.github.jlassiraed.gdpr.core.subject.domain.BelongsToSubject;
import io.github.jlassiraed.gdpr.core.subject.domain.DataSubjectId;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.core.MongoTemplate;

class MongoFingerprintErasureTest {

    static class Contact {
        @PersonalData(indexedIn = "phoneIndex")
        String phone;

        String phoneIndex = "fingerprint";
    }

    @DataSubjectId("id")
    static class Member {
        String id;

        @PersonalData(indexedIn = "emailIndex")
        String email;

        String emailIndex = "fingerprint";

        @ProtectNested
        Contact contact = new Contact();

        Member() {
        }

        Member(String id) {
            this.id = id;
        }
    }

    static class Referencing {
        @BelongsToSubject
        Member owner;

        @PersonalData(indexedIn = "noteIndex")
        String note;

        String noteIndex;
    }

    private final TestMongo mongo = new TestMongo();
    private final MongoTemplate template = new MongoTemplate(mongo.client(), "test");

    @AfterEach
    void stopServer() {
        mongo.close();
    }

    @Test
    void removesOnlyTheFingerprintsOfTheSubject() {
        template.save(new Member("1"));
        template.save(new Member("2"));

        erasure(Member.class).erase(SubjectId.of("1"));

        Member erased = template.findById("1", Member.class);
        Member kept = template.findById("2", Member.class);
        assertThat(template.getDb().getCollection("member").find().first())
                .doesNotContainKey("emailIndex");
        assertThat(erased.email).isNull();
        assertThat(kept.emailIndex).isEqualTo("fingerprint");
        assertThat(kept.contact.phoneIndex).isEqualTo("fingerprint");
    }

    @Test
    void failsWhenTheOwnerIsBehindAReference() {
        var erasure = erasure(Referencing.class);

        assertThatThrownBy(() -> erasure.erase(SubjectId.of("1"))).isInstanceOf(InvalidMappingException.class);
    }

    private FingerprintErasure erasure(Class<?> type) {
        return new FingerprintErasure("mongodb-fingerprints", new MongoSubjectRecordStore(template, () -> List.of(type)));
    }
}
