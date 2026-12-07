package io.github.jlassiraed.gdpr.core.access.port.out;

import io.github.jlassiraed.gdpr.core.access.domain.GuardedOperation;

/**
 * Decides whether the current caller may run an operation. It is asked before anything is done or
 * audited.
 */
@FunctionalInterface
public interface AccessPolicy {

    /** Lets every caller through: access is then left to the application. */
    AccessPolicy ALLOW_ALL = operation -> {};

    /**
     * Returns normally to allow the operation. To refuse it, throws the exception the application
     * expects for a denied access, so that its own error handling applies.
     */
    void check(GuardedOperation operation);
}
