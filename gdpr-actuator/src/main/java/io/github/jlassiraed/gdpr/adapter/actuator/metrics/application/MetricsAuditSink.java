package io.github.jlassiraed.gdpr.adapter.actuator.metrics.application;

import io.github.jlassiraed.gdpr.core.audit.domain.AuditEvent;
import io.github.jlassiraed.gdpr.core.audit.port.out.AuditSink;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.Locale;
import java.util.Objects;

/**
 * Counts the operations in {@code gdpr.operations}, tagged by action and outcome. No tag identifies a
 * subject.
 */
public final class MetricsAuditSink implements AuditSink {

    private final MeterRegistry registry;

    public MetricsAuditSink(MeterRegistry registry) {
        this.registry = Objects.requireNonNull(registry);
    }

    @Override
    public void record(AuditEvent event) {
        registry.counter(
                        "gdpr.operations",
                        "action", event.action().name().toLowerCase(Locale.ROOT),
                        "outcome", event.successful() ? "success" : "failure")
                .increment();
    }
}
