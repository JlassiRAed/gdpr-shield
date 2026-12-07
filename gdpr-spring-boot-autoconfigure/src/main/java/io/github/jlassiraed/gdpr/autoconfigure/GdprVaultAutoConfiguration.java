package io.github.jlassiraed.gdpr.autoconfigure;

import io.github.jlassiraed.gdpr.core.key.port.out.KeyManagementProvider;
import io.github.jlassiraed.gdpr.core.key.port.out.SubjectCipher;
import io.github.jlassiraed.gdpr.core.key.port.out.SubjectKeyRepository;
import io.github.jlassiraed.gdpr.provider.vault.key.application.VaultKeyManagementProvider;
import io.github.jlassiraed.gdpr.provider.vault.key.application.VaultTransitSubjectCipher;
import io.github.jlassiraed.gdpr.provider.vault.key.domain.VaultConnection;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.function.Supplier;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

/** Wraps the data keys with Vault, or delegates the encryption itself to it. */
@AutoConfiguration(
        before = GdprAutoConfiguration.class,
        after = {GdprJpaAutoConfiguration.class, GdprJdbcAutoConfiguration.class, GdprMongoAutoConfiguration.class})
@ConditionalOnClass(VaultTransitSubjectCipher.class)
@ConditionalOnProperty("gdpr.vault.address")
@EnableConfigurationProperties(GdprProperties.class)
public class GdprVaultAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnProperty(name = "gdpr.vault.mode", havingValue = "envelope", matchIfMissing = true)
    KeyManagementProvider keyManagementProvider(GdprProperties properties) {
        return new VaultKeyManagementProvider(connection(properties.vault()), properties.vault().keyName());
    }

    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnProperty(name = "gdpr.vault.mode", havingValue = "delegated")
    SubjectCipher subjectCipher(GdprProperties properties, ObjectProvider<SubjectKeyRepository> keys) {
        // Without persistent tombstones, an erased subject would get a new key after a restart.
        SubjectKeyRepository repository = keys.getIfAvailable(() -> {
            throw new IllegalStateException(
                    "gdpr.vault.mode=delegated needs a persistent SubjectKeyRepository (JPA, JDBC or MongoDB)");
        });
        return new VaultTransitSubjectCipher(connection(properties.vault()), repository);
    }

    private static VaultConnection connection(GdprProperties.Vault vault) {
        return new VaultConnection(vault.address(), token(vault), vault.timeout());
    }

    private static Supplier<String> token(GdprProperties.Vault vault) {
        if (vault.tokenFile() != null) {
            return () -> {
                try {
                    return Files.readString(vault.tokenFile()).strip();
                } catch (IOException e) {
                    throw new UncheckedIOException("Cannot read gdpr.vault.token-file", e);
                }
            };
        }
        if (vault.token() == null) {
            throw new IllegalStateException("Set gdpr.vault.token-file or gdpr.vault.token");
        }
        return vault::token;
    }
}
