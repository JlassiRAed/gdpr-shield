package io.github.jlassiraed.gdpr.adapter.json.export.application;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.jlassiraed.gdpr.core.export.domain.ExportedRecord;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class JsonExportWriterTest {

    @Test
    void writesStructuredJson() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("email", "jane@example.com");
        data.put("birthDate", LocalDate.of(2000, 1, 2));
        data.put("phone", null);
        ByteArrayOutputStream output = new ByteArrayOutputStream();

        new JsonExportWriter().write(Stream.of(new ExportedRecord("crm", "Customer", data)), output);

        assertThat(output.toString()).isEqualTo(
                "{\"records\":[{\"source\":\"crm\",\"type\":\"Customer\",\"data\":"
                        + "{\"email\":\"jane@example.com\",\"birthDate\":\"2000-01-02\",\"phone\":null}}]}");
    }
}
