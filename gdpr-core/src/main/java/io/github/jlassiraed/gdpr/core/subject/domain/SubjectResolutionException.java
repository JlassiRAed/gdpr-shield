package io.github.jlassiraed.gdpr.core.subject.domain;

import io.github.jlassiraed.gdpr.core.GdprException;

/** The owner of some data cannot be determined without ambiguity. */
public class SubjectResolutionException extends GdprException {

    public SubjectResolutionException(String message) {
        super(message);
    }
}
