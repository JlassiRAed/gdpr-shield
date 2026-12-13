package io.github.jlassiraed.gdpr.core.facade.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.entry;
import static org.assertj.core.api.Assertions.tuple;

import io.github.jlassiraed.gdpr.core.CryptoException;
import io.github.jlassiraed.gdpr.core.access.domain.GuardedOperation;
import io.github.jlassiraed.gdpr.core.audit.domain.AuditAction;
import io.github.jlassiraed.gdpr.core.audit.domain.AuditEvent;
import io.github.jlassiraed.gdpr.core.erasure.application.FakeErasureRepository;
import io.github.jlassiraed.gdpr.core.erasure.domain.ErasureIncompleteException;
import io.github.jlassiraed.gdpr.core.erasure.domain.ErasureRecord;
import io.github.jlassiraed.gdpr.core.erasure.domain.ErasureStatus;
import io.github.jlassiraed.gdpr.core.erasure.port.out.ErasureStep;
import io.github.jlassiraed.gdpr.core.export.domain.ExportedRecord;
import io.github.jlassiraed.gdpr.core.export.port.out.PersonalDataSource;
import io.github.jlassiraed.gdpr.core.facade.port.in.Gdpr;
import io.github.jlassiraed.gdpr.core.key.domain.SubjectErasedException;
import io.github.jlassiraed.gdpr.core.protection.application.FakeSubjectCipher;
import io.github.jlassiraed.gdpr.core.protection.domain.PersonalData;
import io.github.jlassiraed.gdpr.core.subject.domain.BelongsToSubject;
import io.github.jlassiraed.gdpr.core.subject.domain.DataSubjectId;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectResolutionException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class DefaultGdprTest {

    private final Gdpr gdpr = DefaultGdpr.builder(new FakeSubjectCipher(), new FakeErasureRepository()).build();
    private final SubjectId jane = SubjectId.of("1");
    private final SubjectId john = SubjectId.of("2");

    static class Person {
        @PersonalData String email = "jane@example.com";
        @PersonalData String phone;
        String country = "FR";
    }

    static class Employee extends Person {
        @PersonalData(storedIn = "encryptedSalary") BigDecimal salary = new BigDecimal("1200.50");
        String encryptedSalary;
    }

    @Test
    void protectsAnnotatedFieldsOnly() {
        Person person = new Person();

        Person result = gdpr.protect(person, jane);

        assertThat(result).isSameAs(person);
        assertThat(person.email).startsWith("gdpr:").doesNotContain("jane");
        assertThat(person.phone).isNull();
        assertThat(person.country).isEqualTo("FR");
    }

    @Test
    void tellsWhichClassesHavePersonalData() {
        assertThat(gdpr.hasPersonalData(Employee.class)).isTrue();
        assertThat(gdpr.hasPersonalData(String.class)).isFalse();
    }

    @Test
    void revealsWhatWasProtected() {
        Person person = gdpr.reveal(gdpr.protect(new Person(), jane), jane);

        assertThat(person.email).isEqualTo("jane@example.com");
    }

    @Test
    void doesNotEncryptTwice() {
        Person person = gdpr.protect(new Person(), jane);
        String encrypted = person.email;

        gdpr.protect(person, jane);

        assertThat(person.email).isEqualTo(encrypted);
    }

    @Test
    void refusesAValueThatOnlyLooksEncrypted() {
        Person person = new Person();
        person.email = "gdpr:typed-by-a-user";

        assertThatThrownBy(() -> gdpr.protect(person, jane)).isInstanceOf(CryptoException.class);
    }

    @Test
    void revealingClearDataChangesNothing() {
        assertThat(gdpr.reveal(new Person(), jane).email).isEqualTo("jane@example.com");
    }

    @Test
    void movesTypedValuesToTheirCompanionAndBack() {
        Employee employee = gdpr.protect(new Employee(), jane);

        assertThat(employee.salary).isNull();
        assertThat(employee.encryptedSalary).startsWith("gdpr:");
        assertThat(employee.email).as("inherited field").startsWith("gdpr:");

        gdpr.protect(employee, jane);
        gdpr.reveal(employee, jane);

        assertThat(employee.salary).isEqualTo(new BigDecimal("1200.50"));
        assertThat(employee.encryptedSalary).isNull();
    }

    @Test
    void leavesTheObjectIntactWhenOneFieldFails() {
        Person john1 = gdpr.protect(new Person(), john);
        Person person = new Person();
        person.phone = john1.email;

        assertThatThrownBy(() -> gdpr.protect(person, jane)).isInstanceOf(CryptoException.class);
        assertThat(person.email).isEqualTo("jane@example.com");
    }

    @Test
    void refusesAValueCopiedFromAnotherField() {
        Person person = gdpr.protect(new Person(), jane);
        person.phone = person.email;

        assertThatThrownBy(() -> gdpr.reveal(person, jane))
                .isInstanceOf(CryptoException.class)
                .hasMessageContaining("another field");
    }

    @DataSubjectId("id")
    static class Account {
        Long id = 1L;
        @PersonalData String email = "jane@example.com";
    }

    static class Address {
        @BelongsToSubject Account account = new Account();
        @PersonalData String street = "1 Example Street";
    }

    @Test
    void protectsForTheOwnerDeclaredByAnnotations() {
        Address address = gdpr.protect(new Address());

        assertThat(gdpr.reveal(address, jane).street).isEqualTo("1 Example Street");
    }

    @Test
    void encryptsNothingWithoutAnOwner() {
        Person person = new Person();

        assertThatThrownBy(() -> gdpr.protect(person)).isInstanceOf(SubjectResolutionException.class);
        assertThat(person.email).isEqualTo("jane@example.com");
    }

    static class Profile {
        @PersonalData(storedIn = "encryptedPhones") List<String> phones = Arrays.asList("1", null, "1");
        @PersonalData(storedIn = "encryptedTags") Set<Integer> tags = new LinkedHashSet<>(List.of(3, 1));
        @PersonalData(storedIn = "encryptedNotes") Map<LocalDate, String> notes = new LinkedHashMap<>();
        @PersonalData(storedIn = "encryptedAliases") String[] aliases = {"JD", null};
        @PersonalData(storedIn = "encryptedHistory") List<List<BigDecimal>> history =
                List.of(List.of(new BigDecimal("1.50")), List.of());
        String encryptedPhones;
        String encryptedTags;
        String encryptedNotes;
        String encryptedAliases;
        String encryptedHistory;
    }

    @Test
    void keepsContentOrderAndNullsOfContainers() {
        Profile profile = new Profile();
        profile.notes.put(LocalDate.EPOCH, null);

        gdpr.protect(profile, jane);
        assertThat(profile.phones).isNull();
        gdpr.reveal(profile, jane);

        assertThat(profile.phones).containsExactly("1", null, "1");
        assertThat(profile.tags).containsExactly(3, 1);
        assertThat(profile.notes).containsExactly(entry(LocalDate.EPOCH, null));
        assertThat(profile.aliases).containsExactly("JD", null);
        assertThat(profile.history).containsExactly(List.of(new BigDecimal("1.50")), List.of());
    }

    @Test
    void forgottenSubjectCanNeitherReadNorWrite() {
        Person person = gdpr.protect(new Person(), jane);

        gdpr.forget(jane);

        assertThatThrownBy(() -> gdpr.reveal(person, jane)).isInstanceOf(SubjectErasedException.class);
        assertThatThrownBy(() -> gdpr.protect(new Person(), jane))
                .isInstanceOf(SubjectErasedException.class);
    }

    @Test
    void tellsWhetherEveryEncryptedFieldIsProtected() {
        Employee employee = new Employee();
        assertThat(gdpr.isProtected(employee)).isFalse();

        gdpr.protect(employee, jane);
        assertThat(gdpr.isProtected(employee)).isTrue();

        gdpr.reveal(employee, jane);
        assertThat(gdpr.isProtected(employee)).isFalse();
    }

    @Test
    void asksTheAccessPolicyBeforeErasingOrExporting() {
        List<GuardedOperation> asked = new ArrayList<>();
        Gdpr guarded = DefaultGdpr.builder(new FakeSubjectCipher(), new FakeErasureRepository())
                .accessPolicy(asked::add)
                .build();

        ErasureRecord record = guarded.forget(jane);
        guarded.export(jane).close();

        assertThat(record.subjectId()).isEqualTo(jane);
        assertThat(asked).containsExactly(GuardedOperation.ERASURE, GuardedOperation.EXPORT);
    }

    @Test
    void doesNothingWhenTheAccessPolicyRefuses() {
        Gdpr guarded = DefaultGdpr.builder(new FakeSubjectCipher(), new FakeErasureRepository())
                .accessPolicy(operation -> {
                    throw new IllegalStateException("denied");
                })
                .build();
        Person person = guarded.protect(new Person(), jane);

        assertThatThrownBy(() -> guarded.forget(jane)).hasMessage("denied");
        assertThat(guarded.reveal(person, jane).email).isEqualTo("jane@example.com");
    }

    @Test
    void auditsEachOperationWithItsOutcome() {
        List<AuditEvent> events = new ArrayList<>();
        Gdpr audited = DefaultGdpr.builder(new FakeSubjectCipher(), new FakeErasureRepository())
                .auditSink(events::add)
                .build();
        Person person = audited.protect(new Person(), jane);
        audited.reveal(person, jane);
        Person forged = new Person();
        forged.email = "gdpr:typed-by-a-user";

        assertThatThrownBy(() -> audited.protect(forged, jane)).isInstanceOf(CryptoException.class);
        audited.forget(jane);

        assertThat(events)
                .extracting(AuditEvent::action, AuditEvent::dataType, AuditEvent::successful)
                .containsExactly(
                        tuple(AuditAction.PROTECT, "Person", true),
                        tuple(AuditAction.REVEAL, "Person", true),
                        tuple(AuditAction.PROTECT, "Person", false),
                        tuple(AuditAction.FORGET, "", true));
    }

    @Test
    void reportsAnIncompleteErasure() {
        List<AuditEvent> events = new ArrayList<>();
        Gdpr gdprWithFailingStep = DefaultGdpr.builder(new FakeSubjectCipher(), new FakeErasureRepository())
                .auditSink(events::add)
                .erasureStep(failingStep("index"))
                .build();

        assertThatThrownBy(() -> gdprWithFailingStep.forget(jane))
                .isInstanceOfSatisfying(ErasureIncompleteException.class, incomplete -> {
                    assertThat(incomplete.record().status()).isEqualTo(ErasureStatus.PARTIALLY_COMPLETED);
                    assertThat(incomplete.record().failedSteps()).containsExactly("index");
                });
        assertThat(events)
                .extracting(AuditEvent::action, AuditEvent::successful)
                .containsExactly(tuple(AuditAction.FORGET, false));
    }

    @Test
    void auditsAnExportWhenItIsAskedFor() {
        Person stored = gdpr.protect(new Person(), jane);
        List<AuditEvent> events = new ArrayList<>();
        Gdpr exporting = DefaultGdpr.builder(new FakeSubjectCipher(), new FakeErasureRepository())
                .auditSink(events::add)
                .dataSource(source("crm", stored))
                .build();

        List<ExportedRecord> exported = exporting.export(jane).toList();

        assertThat(exported).singleElement().satisfies(record -> {
            assertThat(record.source()).isEqualTo("crm");
            assertThat(record.type()).isEqualTo("Person");
            assertThat(record.data()).containsEntry("email", "jane@example.com");
        });
        // Each exported object is decrypted by a reveal, audited as such.
        assertThat(events)
                .extracting(AuditEvent::action, AuditEvent::successful)
                .containsExactly(tuple(AuditAction.EXPORT, true), tuple(AuditAction.REVEAL, true));
    }

    @Test
    void refusedExportReadsNoSourceAndAuditsNothing() {
        List<AuditEvent> events = new ArrayList<>();
        List<SubjectId> read = new ArrayList<>();
        Gdpr guarded = DefaultGdpr.builder(new FakeSubjectCipher(), new FakeErasureRepository())
                .auditSink(events::add)
                .accessPolicy(operation -> {
                    throw new IllegalStateException("denied");
                })
                .dataSource(new PersonalDataSource() {
                    @Override
                    public String name() {
                        return "crm";
                    }

                    @Override
                    public Stream<?> dataOf(SubjectId subjectId) {
                        read.add(subjectId);
                        return Stream.empty();
                    }
                })
                .build();

        assertThatThrownBy(() -> guarded.export(jane)).hasMessage("denied");
        assertThat(read).isEmpty();
        assertThat(events).isEmpty();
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

    private static ErasureStep failingStep(String name) {
        return new ErasureStep() {
            @Override
            public String name() {
                return name;
            }

            @Override
            public void erase(SubjectId subjectId) {
                throw new IllegalStateException("unavailable");
            }
        };
    }
}
