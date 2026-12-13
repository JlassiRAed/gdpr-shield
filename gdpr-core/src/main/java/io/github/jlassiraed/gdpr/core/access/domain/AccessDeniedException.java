package io.github.jlassiraed.gdpr.core.access.domain;

import io.github.jlassiraed.gdpr.core.GdprException;

/** The current caller may not run an operation. The message names what is missing, never personal data. */
public class AccessDeniedException extends GdprException {

    public AccessDeniedException(String message) {
        super(message);
    }
}
