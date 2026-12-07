package io.github.jlassiraed.gdpr.autoconfigure;

import io.github.jlassiraed.gdpr.core.key.port.out.KeyManagementProvider;
import io.github.jlassiraed.gdpr.provider.aws.key.application.AwsKmsProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import software.amazon.awssdk.services.kms.KmsClient;

/** Wraps the data keys with AWS KMS, authenticated by the default credentials such as an IAM role. */
@AutoConfiguration(before = GdprAutoConfiguration.class)
@ConditionalOnClass({KmsClient.class, AwsKmsProvider.class})
@ConditionalOnProperty("gdpr.aws.key-id")
@EnableConfigurationProperties(GdprProperties.class)
public class GdprAwsAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    KmsClient gdprKmsClient(GdprProperties properties) {
        return KmsClient.builder()
                .overrideConfiguration(configuration -> configuration.apiCallTimeout(properties.aws().timeout()))
                .build();
    }

    @Bean
    @ConditionalOnMissingBean
    KeyManagementProvider keyManagementProvider(KmsClient client, GdprProperties properties) {
        return new AwsKmsProvider(client, properties.aws().keyId());
    }
}
