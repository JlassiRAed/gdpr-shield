package io.github.jlassiraed.gdpr.core.protection.application;

import io.github.jlassiraed.gdpr.core.shared.Fields;
import java.lang.reflect.Field;

/** A value waiting to be written into a field. */
record FieldWrite(Field field, Object value) {

    void applyTo(Object entity) {
        Fields.write(field, entity, value);
    }
}
