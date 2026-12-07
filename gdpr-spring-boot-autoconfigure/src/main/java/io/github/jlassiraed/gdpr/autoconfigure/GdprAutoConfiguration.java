package io.github.jlassiraed.gdpr.autoconfigure;

import io.github.jlassiraed.gdpr.core.access.port.out.AccessPolicy;
import io.github.jlassiraed.gdpr.core.subject.application.AnnotationDataSubjectResolver;
import io.github.jlassiraed.gdpr.core.subject.port.out.ReferenceAccess;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import io.github.jlassiraed.gdpr.crypto.index.application.HmacBlindIndexer;
import io.github.jlassiraed.gdpr.core.protection.port.out.BlindIndexer;
import io.github.jlassiraed.gdpr.core.export.port.out.PersonalDataSource;
import io.github.jlassiraed.gdpr.core.audit.port.out.AuditSink;
import io.github.jlassiraed.gdpr.core.key.application.CachingKeyManagementProvider;
import io.github.jlassiraed.gdpr.core.erasure.port.out.ErasureStep;
import io.github.jlassiraed.gdpr.core.erasure.port.out.ErasureRepository;
import io.github.jlassiraed.gdpr.core.key.application.EnvelopeSubjectCipher;
import io.github.jlassiraed.gdpr.core.key.port.out.CipherEngine;
import io.github.jlassiraed.gdpr.core.key.port.out.KeyManagementProvider;
import io.github.jlassiraed.gdpr.core.key.port.out.SubjectCipher;
import io.github.jlassiraed.gdpr.core.key.port.out.SubjectKeyRepository;
import io.github.jlassiraed.gdpr.core.protection.application.DefaultGdpr;
import io.github.jlassiraed.gdpr.core.protection.port.in.Gdpr;
import io.github.jlassiraed.gdpr.core.protection.port.out.ValueCodec;
import io.github.jlassiraed.gdpr.core.subject.port.out.DataSubjectResolver;
import io.github.jlassiraed.gdpr.crypto.cipher.application.AesGcmCipherEngine;
import io.github.jlassiraed.gdpr.provider.local.erasure.application.InMemoryErasureRepository;
import io.github.jlassiraed.gdpr.provider.local.key.application.InMemorySubjectKeyRepository;
import io.github.jlassiraed.gdpr.provider.local.key.application.LocalKeyManagementProvider;
import org.springframework.beans.factory.BeanFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Assembles GDPR Shield. Every bean can be replaced by declaring one of the same type. */
@AutoConfiguration
@EnableConfigurationProperties(GdprProperties.class)
public class GdprAutoConfiguration {

    private static final System.Logger LOGGER = System.getLogger(GdprAutoConfiguration.class.getName());

    @Bean
    @ConditionalOnMissingBean
    Gdpr gdpr(
            SubjectCipher cipher,
            ObjectProvider<DataSubjectResolver> resolver,
            ObjectProvider<ValueCodec<?>> codecs,
            ErasureRepository erasureRepository,
            ObjectProvider<ErasureStep> erasureSteps,
            ObjectProvider<AuditSink> auditSinks,
            ObjectProvider<PersonalDataSource> dataSources,
            ObjectProvider<BlindIndexer> blindIndexer,
            ObjectProvider<AccessPolicy> accessPolicy,
            ObjectProvider<ReferenceAccess> referenceAccess) {
        DefaultGdpr.Builder builder = DefaultGdpr.builder(cipher, erasureRepository);
        accessPolicy.ifAvailable(builder::accessPolicy);
        erasureSteps.orderedStream().forEach(builder::erasureStep);
        referenceAccess.ifAvailable(
                access -> builder.subjectResolver(new AnnotationDataSubjectResolver(access)));
        resolver.ifAvailable(builder::subjectResolver);
        codecs.orderedStream().forEach(builder::codec);
        auditSinks.orderedStream().forEach(builder::auditSink);
        dataSources.orderedStream().forEach(builder::dataSource);
        blindIndexer.ifAvailable(builder::blindIndexer);
        return builder.build();
    }

    @Bean
    @ConditionalOnMissingBean
    ErasureRepository erasureRepository() {
        LOGGER.log(System.Logger.Level.WARNING,
                "GDPR Shield keeps erasure records in memory: unfinished erasures are not retried after a"
                        + " restart. Declare an ErasureRepository bean to store them.");
        return new InMemoryErasureRepository();
    }

    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnProperty("gdpr.blind-index.key")
    BlindIndexer blindIndexer(GdprProperties properties) {
        GdprProperties.BlindIndex index = properties.blindIndex();
        return new HmacBlindIndexer(
                Secrets.decode("gdpr.blind-index.key", index.key()),
                index.previousKeys().stream()
                        .map(key -> Secrets.decode("gdpr.blind-index.previous-keys", key))
                        .toList());
    }

    /** Reports invalid {@code @PersonalData} declarations at startup rather than on first use. */
    @Bean
    SmartInitializingSingleton personalDataValidator(Gdpr gdpr, BeanFactory beanFactory) {
        return new PersonalDataValidator(gdpr, beanFactory);
    }

    /** Skipped as a whole when the application encrypts with its own {@link SubjectCipher}. */
    @Configuration(proxyBeanMethods = false)
    @ConditionalOnMissingBean(SubjectCipher.class)
    static class EnvelopeEncryption {

        @Bean
        SubjectCipher subjectCipher(
                CipherEngine engine, KeyManagementProvider provider, SubjectKeyRepository keys,
                GdprProperties properties) {
            return new EnvelopeSubjectCipher(engine, cached(provider, properties.cache()), keys);
        }

        private static KeyManagementProvider cached(KeyManagementProvider provider, GdprProperties.Cache cache) {
            if (cache == null || cache.timeToLive() == null) {
                return provider;
            }
            return new CachingKeyManagementProvider(provider, cache.timeToLive(), cache.maximumSize());
        }

        @Bean
        @ConditionalOnMissingBean
        CipherEngine cipherEngine() {
            return new AesGcmCipherEngine();
        }

        @Bean
        @ConditionalOnMissingBean
        KeyManagementProvider keyManagementProvider(GdprProperties properties) {
            GdprProperties.Local local = properties.local();
            if (local == null || local.keyEncryptionKey() == null) {
                // A random default key would make data unreadable after a restart without anyone noticing.
                throw new IllegalStateException(
                        "Set gdpr.local.key-encryption-key (256-bit key in Base64)"
                                + " or declare a KeyManagementProvider bean");
            }
            return new LocalKeyManagementProvider(
                    Secrets.decode("gdpr.local.key-encryption-key", local.keyEncryptionKey()),
                    local.previousKeyEncryptionKeys().stream()
                            .map(key -> Secrets.decode("gdpr.local.previous-key-encryption-keys", key))
                            .toList());
        }

        @Bean
        @ConditionalOnMissingBean
        SubjectKeyRepository subjectKeyRepository() {
            LOGGER.log(System.Logger.Level.WARNING,
                    "GDPR Shield keeps keys in memory: protected data becomes unreadable after a restart."
                            + " Declare a SubjectKeyRepository bean to store them.");
            return new InMemorySubjectKeyRepository();
        }
    }
}
