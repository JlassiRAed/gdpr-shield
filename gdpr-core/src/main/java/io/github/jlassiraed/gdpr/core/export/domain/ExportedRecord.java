package io.github.jlassiraed.gdpr.core.export.domain;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The personal data of one object. It holds clear values: handle it as such.
 *
 * @param source name of the data source the object came from
 * @param type simple name of its class
 * @param data clear value of each personal field; nested fields are named {@code outer.inner}
 */
public record ExportedRecord(String source, String type, Map<String, Object> data) {

    public ExportedRecord {
        // Not Map.copyOf: values may be null and the field order is kept.
        data = Collections.unmodifiableMap(new LinkedHashMap<>(data));
    }

    @Override
    public String toString() {
        return "ExportedRecord[source=" + source + ", type=" + type + ", data=***]";
    }
}
