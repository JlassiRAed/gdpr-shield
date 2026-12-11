package io.github.jlassiraed.gdpr.adapter.jpa.protection.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.jlassiraed.gdpr.adapter.jpa.TestDatabase;
import io.github.jlassiraed.gdpr.adapter.jpa.key.application.JpaSubjectKeyRepository;
import io.github.jlassiraed.gdpr.adapter.jpa.key.domain.SubjectKeyEntity;
import io.github.jlassiraed.gdpr.core.CryptoException;
import io.github.jlassiraed.gdpr.core.KeyManagementException;
import io.github.jlassiraed.gdpr.core.key.application.DataKeyRotation;
import io.github.jlassiraed.gdpr.core.key.application.EnvelopeSubjectCipher;
import io.github.jlassiraed.gdpr.core.key.application.KeyRotation;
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
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** The renewal of a data key, with the way a JPA application encrypts its entities again. */
class DataKeyRenewalTest {

    private static final SubjectId SUBJECT = SubjectId.of("1");

    @Entity(name = "Member")
    @Table(name = "member")
    @DataSubjectId("id")
    static class Member {
        @Id Long id;
        @PersonalData @Column(length = 512) String email;
    }

    private Gdpr gdpr;
    private EntityManagerFactory factory;
    private SessionFactory sessions;
    private DataKeyRotation rotation;
    private KeyRotation masterKeyRotation;

    @BeforeEach
    void startDatabase() {
        factory = TestDatabase.create(
                GdprIntegrator.provider(() -> gdpr), SubjectKeyEntity.class, Member.class);
        sessions = factory.unwrap(SessionFactory.class);
        var engine = new AesGcmCipherEngine();
        var provider = new LocalKeyManagementProvider(new byte[32]);
        var keys = new JpaSubjectKeyRepository(factory);
        gdpr = DefaultGdpr.builder(
                        new EnvelopeSubjectCipher(engine, provider, keys), new InMemoryErasureRepository())
                .build();
        rotation = new DataKeyRotation(engine, provider, keys);
        masterKeyRotation = new KeyRotation(provider, keys);
        sessions.inTransaction(session -> {
            Member member = new Member();
            member.id = 1L;
            member.email = "jane@example.com";
            session.persist(member);
        });
    }

    @AfterEach
    void stopDatabase() {
        factory.close();
    }

    @Test
    void keepsDataReadableAcrossARenewal() {
        String before = storedEmail();

        rotation.renew(SUBJECT);
        assertThat(readEmail()).isEqualTo("jane@example.com");
        assertThat(masterKeyRotation.rewrapAll()).isEqualTo(1);
        encryptAgain();
        rotation.retirePrevious(SUBJECT);

        assertThat(storedEmail()).startsWith("gdpr:").isNotEqualTo(before);
        assertThat(readEmail()).isEqualTo("jane@example.com");
    }

    @Test
    void losesWhatWasNotEncryptedAgain() {
        rotation.renew(SUBJECT);
        rotation.retirePrevious(SUBJECT);

        assertThatThrownBy(this::readEmail).isInstanceOf(CryptoException.class);
    }

    @Test
    void refusesASecondRenewalBeforeTheFirstOneEnds() {
        rotation.renew(SUBJECT);

        assertThatThrownBy(() -> rotation.renew(SUBJECT)).isInstanceOf(KeyManagementException.class);
    }

    // A stateless session does not decrypt on load, but encrypts on update.
    private void encryptAgain() {
        sessions.inStatelessTransaction(session -> {
            Member member = session.get(Member.class, 1L);
            gdpr.reveal(member);
            session.update(member);
        });
    }

    private String readEmail() {
        return sessions.fromTransaction(session -> session.find(Member.class, 1L).email);
    }

    private String storedEmail() {
        return sessions.fromSession(session -> session
                .createNativeQuery("select email from member", String.class)
                .getSingleResult());
    }
}
