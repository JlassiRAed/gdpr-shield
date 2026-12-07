package io.github.jlassiraed.gdpr.autoconfigure;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.jlassiraed.gdpr.core.key.port.out.KeyManagementProvider;
import io.github.jlassiraed.gdpr.core.key.port.out.SubjectCipher;
import io.github.jlassiraed.gdpr.core.protection.domain.InvalidMappingException;
import io.github.jlassiraed.gdpr.core.protection.domain.PersonalData;
import io.github.jlassiraed.gdpr.core.protection.port.in.Gdpr;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import io.github.jlassiraed.gdpr.core.subject.port.out.DataSubjectResolver;
import java.util.Base64;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurationPackage;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

class GdprAutoConfigurationTest {

    private static final String KEY =
            "gdpr.local.key-encryption-key=" + Base64.getEncoder().encodeToString(new byte[32]);

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(GdprAutoConfiguration.class));

    static class Customer {
        @PersonalData String email = "jane@example.com";
    }

    @Configuration(proxyBeanMethods = false)
    @AutoConfigurationPackage(basePackages = "io.github.jlassiraed.gdpr.autoconfigure.invalid")
    static class ApplicationWithInvalidClass {}

    @Test
    void providesAWorkingGdprFromTheKey() {
        runner.withPropertyValues(KEY).run(context -> {
            Gdpr gdpr = context.getBean(Gdpr.class);
            Customer customer = gdpr.protect(new Customer(), SubjectId.of("1"));

            assertThat(customer.email).startsWith("gdpr:");
            assertThat(gdpr.reveal(customer, SubjectId.of("1")).email).isEqualTo("jane@example.com");
        });
    }

    @Test
    void usesTheResolverOfTheApplication() {
        runner.withPropertyValues(KEY)
                .withBean(DataSubjectResolver.class, () -> entity -> Optional.of(SubjectId.of("1")))
                .run(context -> assertThat(context.getBean(Gdpr.class).protect(new Customer()).email)
                        .startsWith("gdpr:"));
    }

    @Test
    void explainsAMissingKey() {
        runner.run(context -> assertThat(context)
                .getFailure()
                .rootCause()
                .hasMessageContaining("gdpr.local.key-encryption-key"));
    }

    @Test
    void doesNotQuoteAMalformedKey() {
        runner.withPropertyValues("gdpr.local.key-encryption-key=!secret!")
                .run(context -> assertThat(context)
                        .getFailure()
                        .rootCause()
                        .hasMessage("gdpr.local.key-encryption-key is not valid Base64"));
    }

    @Test
    void needsNoKeyWhenTheApplicationEncryptsItself() {
        runner.withBean(SubjectCipher.class, ExternalCipher::new).run(context -> assertThat(context)
                .hasSingleBean(Gdpr.class)
                .doesNotHaveBean(KeyManagementProvider.class));
    }

    @Test
    void failsAtStartupOnAnInvalidDeclaration() {
        runner.withPropertyValues(KEY)
                .withUserConfiguration(ApplicationWithInvalidClass.class)
                .run(context -> assertThat(context)
                        .getFailure()
                        .isInstanceOf(InvalidMappingException.class));
    }

    private static final class ExternalCipher implements SubjectCipher {
        public byte[] encrypt(byte[] plaintext, SubjectId subjectId) {
            return plaintext;
        }

        public byte[] decrypt(byte[] encrypted, SubjectId subjectId) {
            return encrypted;
        }

        public void destroyKey(SubjectId subjectId) {}
    }
}
