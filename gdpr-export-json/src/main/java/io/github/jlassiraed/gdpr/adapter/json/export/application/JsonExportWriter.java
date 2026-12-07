package io.github.jlassiraed.gdpr.adapter.json.export.application;

import io.github.jlassiraed.gdpr.core.export.domain.ExportedRecord;
import java.io.OutputStream;
import java.util.stream.Stream;
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.json.JsonMapper;

/**
 * Writes {@code {"records":[{"source":..,"type":..,"data":{..}}]}}, one record at a time, so that a
 * large export is not held in memory. The output holds clear personal data.
 */
public final class JsonExportWriter {

    private final JsonMapper json = JsonMapper.builder().build();

    /** Consumes and closes the stream of records. The output is flushed but left open. */
    public void write(Stream<ExportedRecord> records, OutputStream output) {
        try (records; JsonGenerator generator = json.createGenerator(new UnclosedStream(output))) {
            generator.writeStartObject();
            generator.writeArrayPropertyStart("records");
            records.forEach(generator::writePOJO);
            generator.writeEndArray();
            generator.writeEndObject();
        }
    }
}
