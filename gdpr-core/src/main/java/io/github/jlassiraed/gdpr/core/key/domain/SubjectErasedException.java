package io.github.jlassiraed.gdpr.core.key.domain;

import io.github.jlassiraed.gdpr.core.GdprException;

/** The subject was erased: its data can no longer be read, and no new key may be created. */
public class SubjectErasedException extends GdprException {

    public SubjectErasedException() {
        super("The data subject has been erased");
    }
}
