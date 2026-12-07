package io.github.jlassiraed.gdpr.core.audit.port.out;

import io.github.jlassiraed.gdpr.core.audit.domain.AuditEvent;

/**
 * Receives the audit events, to store them or send them elsewhere. An exception thrown here reaches
 * the caller of the library: an operation that cannot be audited does not look successful.
 */
@FunctionalInterface
public interface AuditSink {

    void record(AuditEvent event);
}
