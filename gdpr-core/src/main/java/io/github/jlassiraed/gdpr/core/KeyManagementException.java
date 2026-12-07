package io.github.jlassiraed.gdpr.core;

/** A key could not be protected, recovered, stored or destroyed. */
public class KeyManagementException extends GdprException {

    public KeyManagementException(String message, Throwable cause) {
        super(message, cause);
    }
}
