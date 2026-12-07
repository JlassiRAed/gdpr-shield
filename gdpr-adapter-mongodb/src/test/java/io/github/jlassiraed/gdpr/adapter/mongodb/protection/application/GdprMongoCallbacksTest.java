package io.github.jlassiraed.gdpr.adapter.mongodb.protection.application;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.jlassiraed.gdpr.adapter.mongodb.TestMongo;
import io.github.jlassiraed.gdpr.core.key.application.EnvelopeSubjectCipher;
import io.github.jlassiraed.gdpr.core.protection.application.DefaultGdpr;
import io.github.jlassiraed.gdpr.core.protection.domain.PersonalData;
import io.github.jlassiraed.gdpr.core.protection.port.in.Gdpr;
import io.github.jlassiraed.gdpr.core.subject.domain.DataSubjectId;
import io.github.jlassiraed.gdpr.crypto.cipher.application.AesGcmCipherEngine;
import io.github.jlassiraed.gdpr.provider.local.erasure.application.InMemoryErasureRepository;
import io.github.jlassiraed.gdpr.provider.local.key.application.InMemorySubjectKeyRepository;
import io.github.jlassiraed.gdpr.provider.local.key.application.LocalKeyManagementProvider;
import org.bson.Document;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mapping.callback.EntityCallbacks;

class GdprMongoCallbacksTest {

    @DataSubjectId("id")
    static class Member {
        String id;

        @PersonalData
        String email;

        Member() {
        }

        Member(String id, String email) {
            this.id = id;
            this.email = email;
        }
    }

    private final TestMongo mongo = new TestMongo();
    private final MongoTemplate template = new MongoTemplate(mongo.client(), "test");

    GdprMongoCallbacksTest() {
        Gdpr gdpr = DefaultGdpr.builder(new EnvelopeSubjectCipher(
                        new AesGcmCipherEngine(),
                        new LocalKeyManagementProvider(new byte[32]),
                        new InMemorySubjectKeyRepository()),
                        new InMemoryErasureRepository())
                .build();
        template.setEntityCallbacks(EntityCallbacks.create(
                new GdprMongoCallbacks(() -> gdpr, template::getConverter)));
    }

    @AfterEach
    void stopServer() {
        mongo.close();
    }

    @Test
    void storesEncryptedValuesAndKeepsTheObjectClear() {
        Member member = template.save(new Member("1", "jane@example.com"));

        assertThat(member.email).isEqualTo("jane@example.com");
        assertThat(storedEmail()).startsWith("gdpr:");
        assertThat(template.findById("1", Member.class).email).isEqualTo("jane@example.com");
    }

    @Test
    void protectsAnUpdatedDocument() {
        Member member = template.save(new Member("1", "jane@example.com"));
        member.email = "john@example.com";

        template.save(member);

        assertThat(storedEmail()).startsWith("gdpr:");
        assertThat(template.findById("1", Member.class).email).isEqualTo("john@example.com");
    }

    private String storedEmail() {
        return template.getDb().getCollection("member", Document.class).find().first().getString("email");
    }
}
