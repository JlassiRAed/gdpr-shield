package io.github.jlassiraed.gdpr.adapter.actuator;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.jlassiraed.gdpr.adapter.actuator.health.application.KeyProviderHealthIndicator;
import io.github.jlassiraed.gdpr.adapter.actuator.metrics.application.MetricsAuditSink;
import io.github.jlassiraed.gdpr.core.audit.domain.AuditAction;
import io.github.jlassiraed.gdpr.core.audit.domain.AuditEvent;
import io.github.jlassiraed.gdpr.core.key.domain.DataKey;
import io.github.jlassiraed.gdpr.core.key.domain.WrappedKey;
import io.github.jlassiraed.gdpr.core.key.port.out.KeyManagementProvider;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.boot.health.contributor.Status;

class ActuatorTest {

    @Test
    void countsOperations() {
        var registry = new SimpleMeterRegistry();

        new MetricsAuditSink(registry)
                .record(new AuditEvent(Instant.now(), AuditAction.REVEAL, SubjectId.of("1"), "Customer", false));

        assertThat(registry.get("gdpr.operations").tags("action", "reveal", "outcome", "failure").counter().count())
                .isEqualTo(1);
    }

    @Test
    void reportsAnUnavailableProvider() {
        KeyManagementProvider down = new KeyManagementProvider() {
            @Override
            public WrappedKey wrap(DataKey key) {
                throw new IllegalStateException("unavailable");
            }

            @Override
            public DataKey unwrap(WrappedKey wrappedKey) {
                throw new IllegalStateException("unavailable");
            }
        };

        assertThat(new KeyProviderHealthIndicator(down).health().getStatus()).isEqualTo(Status.DOWN);
    }
}
