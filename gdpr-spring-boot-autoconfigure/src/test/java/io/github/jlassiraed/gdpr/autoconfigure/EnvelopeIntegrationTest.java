package io.github.jlassiraed.gdpr.autoconfigure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.jlassiraed.gdpr.core.CryptoException;
import io.github.jlassiraed.gdpr.core.key.application.EnvelopeSubjectCipher;
import io.github.jlassiraed.gdpr.core.protection.application.DefaultGdpr;
import io.github.jlassiraed.gdpr.core.protection.domain.PersonalData;
import io.github.jlassiraed.gdpr.core.protection.port.in.Gdpr;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import io.github.jlassiraed.gdpr.crypto.cipher.application.AesGcmCipherEngine;
import io.github.jlassiraed.gdpr.provider.local.erasure.application.InMemoryErasureRepository;
import io.github.jlassiraed.gdpr.provider.local.key.application.InMemorySubjectKeyRepository;
import io.github.jlassiraed.gdpr.provider.local.key.application.LocalKeyManagementProvider;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

/** Security and concurrency of the real adapters assembled together. */
class EnvelopeIntegrationTest {

    private final Gdpr gdpr = DefaultGdpr.builder(new EnvelopeSubjectCipher(
                    new AesGcmCipherEngine(),
                    new LocalKeyManagementProvider(new byte[32]),
                    new InMemorySubjectKeyRepository()),
                    new InMemoryErasureRepository())
            .build();
    private final SubjectId jane = SubjectId.of("1");

    static class Customer {
        @PersonalData String email = "jane@example.com";
    }

    @Test
    void concurrentFirstUsesShareOneKey() throws Exception {
        Callable<Customer> protect = () -> gdpr.protect(new Customer(), jane);

        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var results = executor.invokeAll(IntStream.range(0, 100).mapToObj(i -> protect).toList());

            for (Future<Customer> result : results) {
                assertThat(gdpr.reveal(result.get(), jane).email).isEqualTo("jane@example.com");
            }
        }
    }

    @Test
    void dataOfOneSubjectCannotBeReadAsAnother() {
        SubjectId john = SubjectId.of("2");
        gdpr.protect(new Customer(), john);
        Customer janes = gdpr.protect(new Customer(), jane);

        assertThatThrownBy(() -> gdpr.reveal(janes, john)).isInstanceOf(CryptoException.class);
        assertThatThrownBy(() -> gdpr.reveal(janes, jane.inTenant("other")))
                .isInstanceOf(CryptoException.class);
    }
}
