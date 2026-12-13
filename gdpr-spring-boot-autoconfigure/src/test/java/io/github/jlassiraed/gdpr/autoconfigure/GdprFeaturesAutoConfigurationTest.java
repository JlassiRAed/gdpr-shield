package io.github.jlassiraed.gdpr.autoconfigure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.jlassiraed.gdpr.adapter.actuator.health.application.KeyProviderHealthIndicator;
import io.github.jlassiraed.gdpr.adapter.actuator.metrics.application.MetricsAuditSink;
import io.github.jlassiraed.gdpr.adapter.json.export.application.JsonExportWriter;
import io.github.jlassiraed.gdpr.core.access.domain.AccessDeniedException;
import io.github.jlassiraed.gdpr.core.access.port.out.AccessPolicy;
import io.github.jlassiraed.gdpr.core.facade.port.in.Gdpr;
import io.github.jlassiraed.gdpr.core.protection.port.out.BlindIndexer;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import io.github.jlassiraed.gdpr.security.access.application.AuthorityAccessPolicy;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.util.Base64;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class GdprFeaturesAutoConfigurationTest {

    private static final String KEY = Base64.getEncoder().encodeToString(new byte[32]);

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(
                    GdprAccessAutoConfiguration.class,
                    GdprAutoConfiguration.class,
                    GdprObservabilityAutoConfiguration.class))
            .withBean(SimpleMeterRegistry.class)
            .withPropertyValues("gdpr.local.key-encryption-key=" + KEY);

    @Test
    void assemblesMetricsHealthAndExport() {
        runner.run(context -> assertThat(context)
                .hasSingleBean(MetricsAuditSink.class)
                .hasSingleBean(KeyProviderHealthIndicator.class)
                .hasSingleBean(JsonExportWriter.class)
                .doesNotHaveBean(BlindIndexer.class));
    }

    @Test
    void enablesBlindIndexingAndAccessControlWhenConfigured() {
        runner.withPropertyValues(
                        "gdpr.blind-index.key=" + KEY,
                        "gdpr.security.erasure-authority=ERASE",
                        "gdpr.security.export-authority=EXPORT")
                .run(context -> {
                    assertThat(context).hasSingleBean(BlindIndexer.class);
                    assertThat(context).getBean(AccessPolicy.class).isInstanceOf(AuthorityAccessPolicy.class);
                    assertThatThrownBy(() -> context.getBean(Gdpr.class).forget(SubjectId.of("1")))
                            .isInstanceOf(AccessDeniedException.class);
                });
    }
}
