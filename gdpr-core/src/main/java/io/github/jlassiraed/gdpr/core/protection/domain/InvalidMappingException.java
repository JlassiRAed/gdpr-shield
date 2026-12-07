package io.github.jlassiraed.gdpr.core.protection.domain;

import io.github.jlassiraed.gdpr.core.GdprException;

/** A class declares its personal data in a way that cannot be protected. */
public class InvalidMappingException extends GdprException {

    public InvalidMappingException(String message) {
        super(message);
    }
}
