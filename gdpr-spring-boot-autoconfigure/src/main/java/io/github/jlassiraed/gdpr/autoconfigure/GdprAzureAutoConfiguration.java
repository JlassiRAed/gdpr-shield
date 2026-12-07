package io.github.jlassiraed.gdpr.autoconfigure;

import com.azure.core.credential.TokenCredential;
import com.azure.core.util.HttpClientOptions;
import com.azure.identity.DefaultAzureCredentialBuilder;
import com.azure.security.keyvault.keys.cryptography.CryptographyClientBuilder;
import io.github.jlassiraed.gdpr.core.key.port.out.KeyManagementProvider;
import io.github.jlassiraed.gdpr.provider.azure.key.application.AzureKeyVaultProvider;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

/**
 * Wraps the data keys with Azure Key Vault. Authentication uses the {@link TokenCredential} bean of
 * the application, or the default Azure credential, which includes managed identities.
 */
@AutoConfiguration(before = GdprAutoConfiguration.class)
@ConditionalOnClass({AzureKeyVaultProvider.class, DefaultAzureCredentialBuilder.class})
@ConditionalOnProperty("gdpr.azure.key-id")
@EnableConfigurationProperties(GdprProperties.class)
public class GdprAzureAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    KeyManagementProvider keyManagementProvider(
            GdprProperties properties, ObjectProvider<TokenCredential> credentials) {
        TokenCredential credential = credentials.getIfAvailable(() -> new DefaultAzureCredentialBuilder().build());
        HttpClientOptions timeouts = new HttpClientOptions().setResponseTimeout(properties.azure().timeout());
        return new AzureKeyVaultProvider(properties.azure().keyId(), keyId -> new CryptographyClientBuilder()
                .keyIdentifier(keyId)
                .credential(credential)
                .clientOptions(timeouts)
                .buildClient());
    }
}
