package io.github.jlassiraed.gdpr.core.erasure.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.jlassiraed.gdpr.core.erasure.domain.RecordCleanup;
import io.github.jlassiraed.gdpr.core.protection.domain.InvalidMappingException;
import io.github.jlassiraed.gdpr.core.protection.domain.PersonalData;
import io.github.jlassiraed.gdpr.core.protection.domain.ProtectNested;
import io.github.jlassiraed.gdpr.core.retention.port.out.RetentionHold;
import io.github.jlassiraed.gdpr.core.subject.domain.BelongsToSubject;
import io.github.jlassiraed.gdpr.core.subject.domain.DataSubjectId;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ErasedValuesPurgeTest {

    static class Contact {
        @PersonalData String phone;
    }

    @DataSubjectId("id")
    static class Customer {
        Long id;
        @PersonalData String email;
        @PersonalData(storedIn = "encryptedSalary") BigDecimal salary;
        String encryptedSalary;
        @PersonalData(encrypted = false) String country;
        @ProtectNested Contact contact;
    }

    static class Delivery {
        @BelongsToSubject Customer customer;
        @PersonalData String street;
    }

    static class Settings {
        String theme;
    }

    private final SubjectId jane = SubjectId.of("1");

    @Test
    void clearsWhereEveryEncryptedValueIsStored() {
        FakeSubjectRecordStore store = new FakeSubjectRecordStore(true, Customer.class, Settings.class);

        assertThat(new ErasedValuesPurge(store, List.of()).purge(jane)).isTrue();

        assertThat(store.applied).containsExactly(new RecordCleanup(
                Customer.class, Map.of("id", 1L), List.of("email", "encryptedSalary", "contact.phone"), List.of()));
    }

    @Test
    void keepsTheHeldValuesAndReportsThem() {
        FakeSubjectRecordStore store = new FakeSubjectRecordStore(true, Customer.class);
        store.heldValuesRemain = true;
        RetentionHold salaryHold = (subject, type, field) -> field.equals("salary");

        assertThat(new ErasedValuesPurge(store, List.of(salaryHold)).purge(jane)).isFalse();

        assertThat(store.applied).singleElement().satisfies(cleanup -> {
            assertThat(cleanup.clear()).containsExactly("email", "contact.phone");
            assertThat(cleanup.held()).containsExactly("encryptedSalary");
        });
    }

    @Test
    void skipsSubjectsThatCannotOwnARecord() {
        FakeSubjectRecordStore store = new FakeSubjectRecordStore(true, Customer.class);

        new ErasedValuesPurge(store, List.of()).purge(SubjectId.of("not-a-number"));
        new ErasedValuesPurge(store, List.of()).purge(jane.inTenant("acme"));

        assertThat(store.applied).isEmpty();
    }

    @Test
    void findsTheOwnerThroughAReferenceTheStoreFollows() {
        FakeSubjectRecordStore store = new FakeSubjectRecordStore(true, Delivery.class);

        new ErasedValuesPurge(store, List.of()).purge(jane);

        assertThat(store.applied).singleElement()
                .satisfies(cleanup -> assertThat(cleanup.owner()).isEqualTo(Map.of("customer.id", 1L)));
    }

    @Test
    void failsWhenTheStoreCannotFollowTheReferenceToTheOwner() {
        FakeSubjectRecordStore store = new FakeSubjectRecordStore(false, Delivery.class);

        assertThatThrownBy(() -> new ErasedValuesPurge(store, List.of()).purge(jane))
                .isInstanceOf(InvalidMappingException.class);
        assertThat(store.applied).isEmpty();
    }
}
