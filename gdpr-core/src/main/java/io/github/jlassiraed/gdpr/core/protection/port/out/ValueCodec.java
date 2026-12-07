package io.github.jlassiraed.gdpr.core.protection.port.out;

/**
 * Converts values of one type to bytes before encryption, and back after decryption.
 * Decoding the encoded form must give back an equal value. {@code null} is never passed.
 *
 * @param <T> the supported type
 */
public interface ValueCodec<T> {

    Class<T> type();

    byte[] encode(T value);

    T decode(byte[] bytes);
}
