package io.github.jlassiraed.gdpr.core.erasure.domain;

/** Where an erasure request stands. */
public enum ErasureStatus {
    REQUESTED,
    PROCESSING,
    COMPLETED,
    /** The key could not be destroyed: the data is still readable. */
    FAILED,
    /** The key is destroyed but some further cleanup failed. */
    PARTIALLY_COMPLETED
}
