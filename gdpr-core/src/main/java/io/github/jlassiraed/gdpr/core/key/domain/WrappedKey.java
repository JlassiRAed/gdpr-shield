package io.github.jlassiraed.gdpr.core.key.domain;

import java.util.Arrays;

/**
 * The stored form of the key of a subject, opaque and understood only by the component that produced
 * it. In envelope mode it is the data key encrypted by a key encryption key, the only form in which a
 * data key may be stored. In delegated mode it only refers to a key that never leaves the external
 * system.
 */
public final class WrappedKey {

    private final byte[] bytes;

    public WrappedKey(byte[] bytes) {
        if (bytes.length == 0) {
            throw new IllegalArgumentException("A wrapped key must not be empty");
        }
        this.bytes = bytes.clone();
    }

    public byte[] bytes() {
        return bytes.clone();
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof WrappedKey wrapped && Arrays.equals(bytes, wrapped.bytes);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(bytes);
    }

    @Override
    public String toString() {
        return "WrappedKey[***]";
    }
}
