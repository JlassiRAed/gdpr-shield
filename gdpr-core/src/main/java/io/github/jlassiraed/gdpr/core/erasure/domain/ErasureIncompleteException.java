package io.github.jlassiraed.gdpr.core.erasure.domain;

import io.github.jlassiraed.gdpr.core.GdprException;

/** An erasure did not complete. Run it again, or retry the unfinished erasures. */
public class ErasureIncompleteException extends GdprException {

    private final transient ErasureRecord record;

    public ErasureIncompleteException(ErasureRecord record) {
        super("Erasure " + record.id() + " is " + record.status() + ", failed steps: " + record.failedSteps());
        this.record = record;
    }

    public ErasureRecord record() {
        return record;
    }
}
