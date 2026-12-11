package io.github.jlassiraed.gdpr.autoconfigure;

import static org.assertj.core.api.Assertions.assertThat;

import de.bwaldvogel.mongo.MongoServer;
import de.bwaldvogel.mongo.backend.memory.MemoryBackend;
import io.github.jlassiraed.gdpr.adapter.jdbc.audit.application.JdbcAuditSink;
import io.github.jlassiraed.gdpr.adapter.jdbc.key.application.JdbcSubjectKeyRepository;
import io.github.jlassiraed.gdpr.adapter.mongodb.key.application.MongoSubjectKeyRepository;
import io.github.jlassiraed.gdpr.adapter.mongodb.protection.application.GdprMongoCallbacks;
import io.github.jlassiraed.gdpr.core.erasure.application.ErasedDataPurgeService;
import io.github.jlassiraed.gdpr.core.erasure.port.out.ErasedDataPurge;
import io.github.jlassiraed.gdpr.core.key.port.out.SubjectKeyRepository;
import java.util.Base64;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.data.mongodb.autoconfigure.DataMongoAutoConfiguration;
import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration;
import org.springframework.boot.mongodb.autoconfigure.MongoAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class GdprStorageAutoConfigurationTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withPropertyValues("gdpr.local.key-encryption-key=" + Base64.getEncoder().encodeToString(new byte[32]));

    @Test
    void storesTheKeysWithJdbc() {
        runner.withConfiguration(AutoConfigurations.of(
                        DataSourceAutoConfiguration.class, GdprJdbcAutoConfiguration.class, GdprAutoConfiguration.class))
                .withPropertyValues("spring.datasource.url=jdbc:h2:mem:" + UUID.randomUUID())
                .run(context -> assertThat(context.getBean(SubjectKeyRepository.class))
                        .isInstanceOf(JdbcSubjectKeyRepository.class));
    }

    @Test
    void auditsWithJdbcOnlyWithAKeyToPseudonymizeTheSubjects() {
        ApplicationContextRunner jdbcAudit = runner.withConfiguration(AutoConfigurations.of(
                        DataSourceAutoConfiguration.class, GdprJdbcAutoConfiguration.class, GdprAutoConfiguration.class))
                .withPropertyValues(
                        "spring.datasource.url=jdbc:h2:mem:" + UUID.randomUUID(), "gdpr.audit.jdbc=true");

        jdbcAudit.run(context -> assertThat(context).hasFailed().getFailure()
                .rootCause().hasMessageContaining("gdpr.blind-index.key"));
        jdbcAudit.withPropertyValues("gdpr.blind-index.key=" + Base64.getEncoder().encodeToString(new byte[32]))
                .run(context -> assertThat(context).hasSingleBean(JdbcAuditSink.class));
    }

    @Test
    void protectsDocumentsAndStoresTheKeysInMongo() {
        MongoServer server = new MongoServer(new MemoryBackend());
        try {
            runner.withConfiguration(AutoConfigurations.of(
                            MongoAutoConfiguration.class,
                            DataMongoAutoConfiguration.class,
                            GdprMongoAutoConfiguration.class,
                            GdprAutoConfiguration.class))
                    .withPropertyValues("spring.mongodb.uri=" + server.bindAndGetConnectionString() + "/test")
                    .run(context -> {
                        assertThat(context).hasSingleBean(GdprMongoCallbacks.class);
                        assertThat(context.getBean(SubjectKeyRepository.class))
                                .isInstanceOf(MongoSubjectKeyRepository.class);
                    });
        } finally {
            server.shutdown();
        }
    }

    @Test
    void schedulesThePurgeOnlyWhenEnabled() {
        ApplicationContextRunner jdbc = runner.withConfiguration(AutoConfigurations.of(
                DataSourceAutoConfiguration.class,
                GdprJdbcAutoConfiguration.class,
                GdprAutoConfiguration.class,
                GdprPurgeAutoConfiguration.class))
                .withPropertyValues("spring.datasource.url=jdbc:h2:mem:" + UUID.randomUUID());

        jdbc.run(context -> assertThat(context).doesNotHaveBean(ErasedDataPurgeService.class));
        jdbc.withPropertyValues("gdpr.purge.enabled=true")
                .withBean(ErasedDataPurge.class, () -> subjectId -> true)
                .run(context -> assertThat(context).hasSingleBean(ErasedDataPurgeService.class));
        // Without anything to purge, subjects would be reported purged with their data kept.
        jdbc.withPropertyValues("gdpr.purge.enabled=true")
                .run(context -> assertThat(context).hasFailed());
    }
}
