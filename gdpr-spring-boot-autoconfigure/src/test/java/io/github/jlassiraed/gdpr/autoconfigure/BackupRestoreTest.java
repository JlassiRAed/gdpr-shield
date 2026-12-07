package io.github.jlassiraed.gdpr.autoconfigure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.jlassiraed.gdpr.core.key.domain.SubjectErasedException;
import io.github.jlassiraed.gdpr.core.key.application.EnvelopeSubjectCipher;
import io.github.jlassiraed.gdpr.core.key.domain.WrappedKey;
import io.github.jlassiraed.gdpr.core.key.port.out.KeyManagementProvider;
import io.github.jlassiraed.gdpr.core.key.port.out.SubjectKeyRepository;
import io.github.jlassiraed.gdpr.core.protection.application.DefaultGdpr;
import io.github.jlassiraed.gdpr.core.protection.domain.PersonalData;
import io.github.jlassiraed.gdpr.core.protection.port.in.Gdpr;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import io.github.jlassiraed.gdpr.crypto.cipher.application.AesGcmCipherEngine;
import io.github.jlassiraed.gdpr.provider.local.erasure.application.InMemoryErasureRepository;
import io.github.jlassiraed.gdpr.provider.local.key.application.InMemorySubjectKeyRepository;
import io.github.jlassiraed.gdpr.provider.local.key.application.LocalKeyManagementProvider;
import org.junit.jupiter.api.Test;

/** The restore procedure of {@code documentation/erasure.md}. */
class BackupRestoreTest {

    private static final SubjectId SUBJECT = SubjectId.of("42");

    private final KeyManagementProvider provider = new LocalKeyManagementProvider(new byte[32]);

    @Test
    void erasingAgainAfterARestoreMakesTheDataUnreadableAgain() {
        InMemorySubjectKeyRepository keys = new InMemorySubjectKeyRepository();
        Gdpr gdpr = gdpr(keys);
        Contact contact = gdpr.protect(new Contact("someone@example.org"), SUBJECT);
        WrappedKey backup = keys.find(SUBJECT).orElseThrow();
        gdpr.forget(SUBJECT);

        InMemorySubjectKeyRepository restoredKeys = new InMemorySubjectKeyRepository();
        restoredKeys.saveIfAbsent(SUBJECT, backup);
        Gdpr restored = gdpr(restoredKeys);
        restored.forget(SUBJECT);

        assertThatThrownBy(() -> restored.reveal(contact, SUBJECT))
                .isInstanceOf(SubjectErasedException.class);
        assertThat(contact.email).doesNotContain("someone");
    }

    private Gdpr gdpr(SubjectKeyRepository keys) {
        return DefaultGdpr.builder(
                        new EnvelopeSubjectCipher(new AesGcmCipherEngine(), provider, keys),
                        new InMemoryErasureRepository())
                .build();
    }

    private static final class Contact {

        @PersonalData
        private String email;

        private Contact(String email) {
            this.email = email;
        }
    }
}
