package io.github.jlassiraed.gdpr.autoconfigure;

import io.github.jlassiraed.gdpr.adapter.actuator.health.application.KeyProviderHealthIndicator;
import io.github.jlassiraed.gdpr.adapter.actuator.metrics.application.MetricsAuditSink;
import io.github.jlassiraed.gdpr.adapter.json.export.application.JsonExportWriter;
import io.github.jlassiraed.gdpr.core.key.port.out.KeyManagementProvider;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Metrics, health of the key provider and JSON export, each only if its library is present. */
@AutoConfiguration(
        afterName = {
            "org.springframework.boot.micrometer.metrics.autoconfigure.CompositeMeterRegistryAutoConfiguration",
            "io.github.jlassiraed.gdpr.autoconfigure.GdprAutoConfiguration"
        })
public class GdprObservabilityAutoConfiguration {

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnClass({MeterRegistry.class, MetricsAuditSink.class})
    static class Metrics {

        @Bean
        @ConditionalOnProperty(name = "gdpr.metrics.enabled", havingValue = "true", matchIfMissing = true)
        @ConditionalOnBean(MeterRegistry.class)
        MetricsAuditSink gdprMetrics(MeterRegistry registry) {
            return new MetricsAuditSink(registry);
        }
    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnClass({HealthIndicator.class, KeyProviderHealthIndicator.class})
    @ConditionalOnBean(KeyManagementProvider.class)
    static class Health {

        @Bean
        @ConditionalOnProperty(name = "management.health.gdpr.enabled", havingValue = "true", matchIfMissing = true)
        KeyProviderHealthIndicator gdprHealthIndicator(KeyManagementProvider provider) {
            return new KeyProviderHealthIndicator(provider);
        }
    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnClass(JsonExportWriter.class)
    static class JsonExport {

        @Bean
        @ConditionalOnMissingBean
        JsonExportWriter jsonExportWriter() {
            return new JsonExportWriter();
        }
    }
}
