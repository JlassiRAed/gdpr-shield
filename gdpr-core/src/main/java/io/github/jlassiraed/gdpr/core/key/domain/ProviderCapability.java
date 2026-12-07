package io.github.jlassiraed.gdpr.core.key.domain;

/**
 * What a key management provider is able to do. The library makes no decision on it: capabilities are
 * reported, by the health indicator for instance, so that operators can check what the provider offers.
 */
public enum ProviderCapability {
    /** Protects data keys with a key encryption key. */
    WRAPPING,
    /** Encrypts the data itself, so that data keys never leave it. */
    ENCRYPTION,
    /** Re-protects a data key with a newer version of the key encryption key. */
    ROTATION,
    /** Destroys the key of one subject, so that no copy of a database can bring it back. */
    DESTRUCTION,
    /** Can restore a destroyed or deleted key: whoever assesses the erasure guarantees must know it. */
    RECOVERY
}
