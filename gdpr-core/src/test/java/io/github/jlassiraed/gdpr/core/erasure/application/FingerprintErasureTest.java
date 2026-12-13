package io.github.jlassiraed.gdpr.core.erasure.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.jlassiraed.gdpr.core.erasure.domain.RecordCleanup;
import io.github.jlassiraed.gdpr.core.protection.domain.InvalidMappingException;
import io.github.jlassiraed.gdpr.core.protection.domain.PersonalData;
import io.github.jlassiraed.gdpr.core.subject.domain.BelongsToSubject;
import io.github.jlassiraed.gdpr.core.subject.domain.DataSubjectId;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class FingerprintErasureTest {

    @DataSubjectId(value = "id", tenant = "tenant")
    static class Account {
        String id;
        String tenant;
        @PersonalData(indexedIn = "emailIndex") String email;
        String emailIndex;
        @PersonalData String phone;
    }

    static class Unowned {
        @PersonalData(indexedIn = "nameIndex") String name;
        String nameIndex;
    }

    static class Order {
        @BelongsToSubject Account account;
        @PersonalData(indexedIn = "noteIndex") String note;
        String noteIndex;
    }

    private final SubjectId jane = SubjectId.of("1").inTenant("acme");

    @Test
    void clearsTheFingerprintsOfTheSubject() {
        FakeSubjectRecordStore store = new FakeSubjectRecordStore(true, Account.class);

        new FingerprintErasure("fingerprints", store).erase(jane);

        assertThat(store.applied).containsExactly(new RecordCleanup(
                Account.class, Map.of("id", "1", "tenant", "acme"), List.of("emailIndex"), List.of()));
    }

    @Test
    void keepsTheNameItWasGiven() {
        assertThat(new FingerprintErasure("jpa-fingerprints", new FakeSubjectRecordStore(true)).name())
                .isEqualTo("jpa-fingerprints");
    }

    @Test
    void failsWhenFingerprintsHaveNoOwner() {
        FakeSubjectRecordStore store = new FakeSubjectRecordStore(true, Unowned.class);

        assertThatThrownBy(() -> new FingerprintErasure("fingerprints", store).erase(jane))
                .isInstanceOf(InvalidMappingException.class);
    }

    @Test
    void failsWhenTheStoreCannotFollowTheReferenceToTheOwner() {
        FakeSubjectRecordStore store = new FakeSubjectRecordStore(false, Order.class);

        assertThatThrownBy(() -> new FingerprintErasure("fingerprints", store).erase(jane))
                .isInstanceOf(InvalidMappingException.class);
    }
}
