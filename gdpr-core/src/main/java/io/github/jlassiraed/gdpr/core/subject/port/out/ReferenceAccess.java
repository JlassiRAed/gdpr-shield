package io.github.jlassiraed.gdpr.core.subject.port.out;

import java.lang.reflect.Field;

/**
 * Reads a field of an object met while looking for the owner. A persistence framework needs its own
 * implementation when references may be lazy proxies, whose fields are empty.
 */
@FunctionalInterface
public interface ReferenceAccess {

    Object read(Object reference, Field field);
}
