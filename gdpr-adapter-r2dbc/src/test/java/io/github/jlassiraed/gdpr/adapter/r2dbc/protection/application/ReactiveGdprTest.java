package io.github.jlassiraed.gdpr.adapter.r2dbc.protection.application;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.jlassiraed.gdpr.core.key.application.EnvelopeSubjectCipher;
import io.github.jlassiraed.gdpr.core.protection.application.DefaultGdpr;
import io.github.jlassiraed.gdpr.core.protection.domain.PersonalData;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import io.github.jlassiraed.gdpr.crypto.cipher.application.AesGcmCipherEngine;
import io.github.jlassiraed.gdpr.provider.local.erasure.application.InMemoryErasureRepository;
import io.github.jlassiraed.gdpr.provider.local.key.application.InMemorySubjectKeyRepository;
import io.github.jlassiraed.gdpr.provider.local.key.application.LocalKeyManagementProvider;
import org.junit.jupiter.api.Test;

class ReactiveGdprTest {

    static class Customer {
        @PersonalData
        String email = "jane@example.com";
    }

    @Test
    void protectsAndRevealsOnSubscription() {
        ReactiveGdpr gdpr = new ReactiveGdpr(DefaultGdpr.builder(new EnvelopeSubjectCipher(
                        new AesGcmCipherEngine(),
                        new LocalKeyManagementProvider(new byte[32]),
                        new InMemorySubjectKeyRepository()),
                        new InMemoryErasureRepository())
                .build());
        SubjectId subject = SubjectId.of("1");

        Customer stored = gdpr.protect(new Customer(), subject).block();

        assertThat(stored.email).startsWith("gdpr:");
        assertThat(gdpr.reveal(stored, subject).block().email).isEqualTo("jane@example.com");
    }
}
