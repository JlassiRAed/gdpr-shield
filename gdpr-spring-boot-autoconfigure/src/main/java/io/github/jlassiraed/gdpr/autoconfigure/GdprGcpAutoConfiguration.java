package io.github.jlassiraed.gdpr.autoconfigure;

import com.google.cloud.kms.v1.KeyManagementServiceClient;
import io.github.jlassiraed.gdpr.core.key.port.out.KeyManagementProvider;
import io.github.jlassiraed.gdpr.provider.gcp.key.application.GcpKmsProvider;
import java.io.IOException;
import java.io.UncheckedIOException;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

/** Wraps the data keys with Google Cloud KMS, authenticated by the application default credentials. */
@AutoConfiguration(before = GdprAutoConfiguration.class)
@ConditionalOnClass({KeyManagementServiceClient.class, GcpKmsProvider.class})
@ConditionalOnProperty("gdpr.gcp.key-name")
@EnableConfigurationProperties(GdprProperties.class)
public class GdprGcpAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    KeyManagementServiceClient gdprKmsClient() {
        try {
            return KeyManagementServiceClient.create();
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot create the Cloud KMS client", e);
        }
    }

    @Bean
    @ConditionalOnMissingBean
    KeyManagementProvider keyManagementProvider(KeyManagementServiceClient client, GdprProperties properties) {
        return new GcpKmsProvider(client, properties.gcp().keyName());
    }
}
