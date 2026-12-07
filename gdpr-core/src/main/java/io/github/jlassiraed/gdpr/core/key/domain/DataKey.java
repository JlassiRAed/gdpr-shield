package io.github.jlassiraed.gdpr.core.key.domain;

/** A data encryption key in clear form. It must stay in memory and never be stored or logged. */
public final class DataKey {

    private final byte[] bytes;

    public DataKey(byte[] bytes) {
        if (bytes.length == 0) {
            throw new IllegalArgumentException("A key must not be empty");
        }
        this.bytes = bytes.clone();
    }

    public byte[] bytes() {
        return bytes.clone();
    }

    @Override
    public String toString() {
        return "DataKey[***]";
    }
}
