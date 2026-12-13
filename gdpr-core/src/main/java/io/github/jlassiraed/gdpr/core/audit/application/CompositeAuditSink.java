package io.github.jlassiraed.gdpr.core.audit.application;

import io.github.jlassiraed.gdpr.core.audit.domain.AuditEvent;
import io.github.jlassiraed.gdpr.core.audit.port.out.AuditSink;
import java.util.List;

/** Records each event in every sink, in order. Without any sink, events are dropped. */
public final class CompositeAuditSink implements AuditSink {

    private final List<AuditSink> sinks;

    public CompositeAuditSink(List<AuditSink> sinks) {
        this.sinks = List.copyOf(sinks);
    }

    @Override
    public void record(AuditEvent event) {
        sinks.forEach(sink -> sink.record(event));
    }
}
