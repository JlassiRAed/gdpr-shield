package io.github.jlassiraed.gdpr.core;

/** An encryption or decryption failed. The operation must be aborted. */
public class CryptoException extends GdprException {

    public CryptoException(String message) {
        super(message);
    }

    public CryptoException(String message, Throwable cause) {
        super(message, cause);
    }
}
