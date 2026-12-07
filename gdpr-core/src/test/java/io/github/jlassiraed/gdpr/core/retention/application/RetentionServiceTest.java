package io.github.jlassiraed.gdpr.core.retention.application;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.jlassiraed.gdpr.core.protection.domain.PersonalData;
import io.github.jlassiraed.gdpr.core.protection.domain.RetentionPeriod;
import io.github.jlassiraed.gdpr.core.retention.domain.ExpiredField;
import io.github.jlassiraed.gdpr.core.retention.domain.RetainedObject;
import io.github.jlassiraed.gdpr.core.retention.port.out.RetentionHold;
import io.github.jlassiraed.gdpr.core.retention.port.out.RetentionSource;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class RetentionServiceTest {

    static class Contact {
        @PersonalData(storedIn = "encryptedAge")
        @RetentionPeriod("P1Y")
        Integer age;
        String encryptedAge = "gdpr:x";

        @RetentionPeriod("P1Y")
        String notes = "note";

        @RetentionPeriod("P10Y")
        String contract = "signed";
    }

    private final Contact contact = new Contact();
    private final List<Object> saved = new ArrayList<>();
    private final Clock now = Clock.fixed(Instant.parse("2026-06-01T00:00:00Z"), ZoneOffset.UTC);

    private final RetentionSource source = new RetentionSource() {
        @Override
        public Stream<RetainedObject> candidates() {
            return Stream.of(new RetainedObject(contact, SubjectId.of("1"), Instant.parse("2024-01-01T00:00:00Z")));
        }

        @Override
        public void save(Object entity) {
            saved.add(entity);
        }
    };

    @Test
    void changesNothingOnADryRun() {
        var report = new RetentionService(List.of(), now).dryRun(source);

        assertThat(report.expired()).extracting(ExpiredField::field).containsExactly("age", "notes");
        assertThat(contact.notes).isEqualTo("note");
        assertThat(saved).isEmpty();
    }

    @Test
    void removesExpiredValuesExceptHeldOnes() {
        RetentionHold hold = (subject, type, field) -> field.equals("notes");

        new RetentionService(List.of(hold), now).purge(source);

        assertThat(contact.encryptedAge).isNull();
        assertThat(contact.notes).isEqualTo("note");
        assertThat(contact.contract).isEqualTo("signed");
        assertThat(saved).containsExactly(contact);
    }
}
