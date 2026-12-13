package io.github.jlassiraed.gdpr.core.export.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import io.github.jlassiraed.gdpr.core.access.port.out.AccessPolicy;
import io.github.jlassiraed.gdpr.core.audit.domain.AuditAction;
import io.github.jlassiraed.gdpr.core.audit.domain.AuditEvent;
import io.github.jlassiraed.gdpr.core.export.domain.ExportedRecord;
import io.github.jlassiraed.gdpr.core.export.port.out.PersonalDataSource;
import io.github.jlassiraed.gdpr.core.protection.application.DefaultDataProtection;
import io.github.jlassiraed.gdpr.core.protection.application.FakeSubjectCipher;
import io.github.jlassiraed.gdpr.core.protection.domain.PersonalData;
import io.github.jlassiraed.gdpr.core.protection.port.in.DataProtection;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class ExportServiceTest {

    static class Person {
        @PersonalData String email = "jane@example.com";
        @PersonalData(encrypted = false) String country = "FR";
    }

    private final SubjectId jane = SubjectId.of("1");
    private final Clock clock = Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC);
    private final List<AuditEvent> events = new ArrayList<>();
    private final DataProtection protection = DefaultDataProtection
            .builder(new FakeSubjectCipher(), entity -> Optional.empty())
            .auditSink(events::add)
            .clock(clock)
            .build();

    @Test
    void exportsTheClearValuesOfEverySource() {
        Person stored = protection.protect(new Person(), jane);
        events.clear();

        List<ExportedRecord> exported = service(AccessPolicy.ALLOW_ALL, source("crm", stored)).export(jane).toList();

        assertThat(exported).singleElement().satisfies(record -> {
            assertThat(record.source()).isEqualTo("crm");
            assertThat(record.type()).isEqualTo("Person");
            assertThat(record.data())
                    .containsEntry("email", "jane@example.com")
                    .containsEntry("country", "FR");
        });
    }

    @Test
    void auditsTheExportThenEachDecryptedObject() {
        Person stored = protection.protect(new Person(), jane);
        events.clear();

        service(AccessPolicy.ALLOW_ALL, source("crm", stored)).export(jane).toList();

        assertThat(events)
                .extracting(AuditEvent::action, AuditEvent::dataType, AuditEvent::at)
                .containsExactly(
                        tuple(AuditAction.EXPORT, "", clock.instant()),
                        tuple(AuditAction.REVEAL, "Person", clock.instant()));
    }

    @Test
    void readsNothingWhenTheAccessPolicyRefuses() {
        List<SubjectId> read = new ArrayList<>();
        PersonalDataSource spy = new PersonalDataSource() {
            @Override
            public String name() {
                return "crm";
            }

            @Override
            public Stream<?> dataOf(SubjectId subjectId) {
                read.add(subjectId);
                return Stream.empty();
            }
        };
        ExportService guarded = service(operation -> {
            throw new IllegalStateException("denied");
        }, spy);

        assertThatThrownBy(() -> guarded.export(jane)).hasMessage("denied");
        assertThat(read).isEmpty();
        assertThat(events).isEmpty();
    }

    private ExportService service(AccessPolicy accessPolicy, PersonalDataSource source) {
        return new ExportService(protection, List.of(source), accessPolicy, events::add, clock);
    }

    private static PersonalDataSource source(String name, Object... objects) {
        return new PersonalDataSource() {
            @Override
            public String name() {
                return name;
            }

            @Override
            public Stream<?> dataOf(SubjectId subjectId) {
                return Stream.of(objects);
            }
        };
    }
}
