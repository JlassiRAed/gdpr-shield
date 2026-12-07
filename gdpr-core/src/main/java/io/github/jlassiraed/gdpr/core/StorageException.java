package io.github.jlassiraed.gdpr.core;

/** The records kept by the library, such as erasure records or audit events, could not be read or written. */
public class StorageException extends GdprException {

    public StorageException(String message) {
        super(message);
    }
}
