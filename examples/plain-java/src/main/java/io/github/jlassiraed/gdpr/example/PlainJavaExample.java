package io.github.jlassiraed.gdpr.example;

import io.github.jlassiraed.gdpr.core.key.application.EnvelopeSubjectCipher;
import io.github.jlassiraed.gdpr.core.key.domain.SubjectErasedException;
import io.github.jlassiraed.gdpr.core.protection.application.DefaultGdpr;
import io.github.jlassiraed.gdpr.core.protection.port.in.Gdpr;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import io.github.jlassiraed.gdpr.crypto.cipher.application.AesGcmCipherEngine;
import io.github.jlassiraed.gdpr.provider.local.erasure.application.InMemoryErasureRepository;
import io.github.jlassiraed.gdpr.provider.local.key.application.InMemorySubjectKeyRepository;
import io.github.jlassiraed.gdpr.provider.local.key.application.LocalKeyManagementProvider;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.util.List;

public final class PlainJavaExample {

    public static void main(String[] args) {
        Gdpr gdpr = createGdpr();
        // Fictitious data.
        Customer customer = new Customer(1, "Jane Example", "jane@example.com",
                LocalDate.of(1990, 5, 17), List.of("+33 1 00 00 00 00"));
        print("Before protect", customer);

        // The owner is read from @DataSubjectId.
        gdpr.protect(customer);
        print("After protect: this is what you would save", customer);

        gdpr.reveal(customer);
        print("After reveal", customer);

        gdpr.protect(customer);
        gdpr.forget(SubjectId.of("1"));
        try {
            gdpr.reveal(customer);
        } catch (SubjectErasedException e) {
            print("After forget: " + e.getMessage(), customer);
        }
    }

    static Gdpr createGdpr() {
        // Random for the demonstration only: a real application must keep the same key.
        byte[] keyEncryptionKey = new byte[32];
        new SecureRandom().nextBytes(keyEncryptionKey);
        return DefaultGdpr.builder(new EnvelopeSubjectCipher(
                        new AesGcmCipherEngine(),
                        new LocalKeyManagementProvider(keyEncryptionKey),
                        new InMemorySubjectKeyRepository()),
                        new InMemoryErasureRepository())
                .build();
    }

    private static void print(String title, Customer customer) {
        System.out.println("\n--- " + title + " ---\n" + customer);
    }
}
