package io.github.jlassiraed.gdpr.core;

/**
 * Root of all GDPR Shield errors. Messages must never contain personal data or key material.
 */
public class GdprException extends RuntimeException {

    public GdprException(String message) {
        super(message);
    }

    public GdprException(String message, Throwable cause) {
        super(message, cause);
    }
}
