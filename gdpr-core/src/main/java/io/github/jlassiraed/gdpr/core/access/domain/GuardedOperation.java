package io.github.jlassiraed.gdpr.core.access.domain;

/** The operations that an access policy is asked about, because they act on all the data of a subject. */
public enum GuardedOperation {
    ERASURE,
    EXPORT
}
