package io.github.jlassiraed.gdpr.core.retention.port.out;

import io.github.jlassiraed.gdpr.core.retention.domain.RetainedObject;
import java.util.stream.Stream;

/** The objects subject to retention periods, and the way to save them once purged. */
public interface RetentionSource {

    Stream<RetainedObject> candidates();

    void save(Object entity);
}
