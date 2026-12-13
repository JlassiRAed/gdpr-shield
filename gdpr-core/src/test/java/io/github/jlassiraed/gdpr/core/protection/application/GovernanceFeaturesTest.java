package io.github.jlassiraed.gdpr.core.protection.application;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.jlassiraed.gdpr.core.audit.domain.AuditAction;
import io.github.jlassiraed.gdpr.core.audit.domain.AuditEvent;
import io.github.jlassiraed.gdpr.core.erasure.application.FakeErasureRepository;
import io.github.jlassiraed.gdpr.core.export.domain.ExportedRecord;
import io.github.jlassiraed.gdpr.core.export.port.out.PersonalDataSource;
import io.github.jlassiraed.gdpr.core.facade.application.DefaultGdpr;
import io.github.jlassiraed.gdpr.core.facade.port.in.Gdpr;
import io.github.jlassiraed.gdpr.core.protection.domain.PersonalData;
import io.github.jlassiraed.gdpr.core.protection.domain.ProtectNested;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class GovernanceFeaturesTest {

    static class Address {
        @PersonalData
        String street;
        Customer resident;

        Address(String street) {
            this.street = street;
        }
    }

    static class Customer {
        @PersonalData(indexedIn = "emailIndex", paddedTo = 64)
        String email;
        String emailIndex;

        @PersonalData(encrypted = false)
        String country = "FR";

        @ProtectNested
        List<Address> addresses = new ArrayList<>();

        Customer(String email) {
            this.email = email;
        }
    }

    private final SubjectId jane = SubjectId.of("1");
    private final List<AuditEvent> events = new ArrayList<>();

    private Gdpr gdpr(PersonalDataSource... sources) {
        DefaultGdpr.Builder builder = DefaultGdpr.builder(new FakeSubjectCipher(), new FakeErasureRepository())
                .auditSink(events::add)
                .blindIndexer((context, value) -> List.of(context.length() + ":" + new String(value, StandardCharsets.UTF_8)));
        Stream.of(sources).forEach(builder::dataSource);
        return builder.build();
    }

    private static Customer customer() {
        Customer customer = new Customer("jane@example.com");
        customer.addresses.add(new Address("1 Test Street"));
        return customer;
    }

    @Test
    void protectsNestedObjectsAndFingerprintsSearchableValues() {
        Gdpr gdpr = gdpr();
        Customer customer = gdpr.protect(customer(), jane);

        assertThat(customer.email).startsWith("gdpr:p:");
        assertThat(customer.addresses.getFirst().street).startsWith("gdpr:");
        assertThat(customer.country).isEqualTo("FR");
        assertThat(gdpr.searchFingerprints("default", Customer.class, "email", "jane@example.com"))
                .containsExactly(customer.emailIndex);

        gdpr.reveal(customer, jane);

        assertThat(customer.email).isEqualTo("jane@example.com");
        assertThat(customer.addresses.getFirst().street).isEqualTo("1 Test Street");
    }

    @Test
    void removesTheFingerprintOfARemovedValue() {
        Gdpr gdpr = gdpr();
        Customer customer = gdpr.protect(customer(), jane);
        customer.email = null;

        gdpr.protect(customer, jane);

        assertThat(customer.emailIndex).isNull();
    }

    @Test
    void endsOnCyclicReferences() {
        Customer customer = customer();
        customer.addresses.getFirst().resident = customer;

        assertThat(gdpr().protect(customer, jane).email).startsWith("gdpr:");
    }

    @Test
    void exportsClearValuesOfEveryPersonalField() {
        Gdpr protector = gdpr();
        PersonalDataSource source = new PersonalDataSource() {
            @Override
            public String name() {
                return "crm";
            }

            @Override
            public Stream<?> dataOf(SubjectId subjectId) {
                return Stream.of(protector.protect(customer(), subjectId));
            }
        };

        List<ExportedRecord> export = gdpr(source).export(jane).toList();

        assertThat(export).singleElement().satisfies(record -> assertThat(record.data())
                .containsEntry("email", "jane@example.com")
                .containsEntry("country", "FR")
                .containsEntry("addresses.street", "1 Test Street"));
        assertThat(events).extracting(AuditEvent::action).contains(AuditAction.EXPORT);
    }

    @Test
    void auditsWithoutPersonalData() {
        gdpr().protect(customer(), jane);

        assertThat(events).singleElement().satisfies(event -> {
            assertThat(event.action()).isEqualTo(AuditAction.PROTECT);
            assertThat(event.dataType()).isEqualTo("Customer");
            assertThat(event.successful()).isTrue();
            assertThat(event.toString()).doesNotContain("jane@example.com").contains("value=***");
        });
    }
}
