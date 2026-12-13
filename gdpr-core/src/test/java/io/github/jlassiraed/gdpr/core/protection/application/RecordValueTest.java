package io.github.jlassiraed.gdpr.core.protection.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.jlassiraed.gdpr.core.erasure.application.FakeErasureRepository;
import io.github.jlassiraed.gdpr.core.facade.application.DefaultGdpr;
import io.github.jlassiraed.gdpr.core.facade.port.in.Gdpr;
import io.github.jlassiraed.gdpr.core.protection.domain.InvalidMappingException;
import io.github.jlassiraed.gdpr.core.protection.domain.PersonalData;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class RecordValueTest {

    private static final SubjectId SUBJECT = SubjectId.of("1");

    record Address(String street, Integer number, List<LocalDate> stays) {}

    record Node(Node next) {}

    record Box<T>(T content) {}

    static class Customer {
        @PersonalData(storedIn = "encryptedAddresses")
        List<Address> addresses;

        String encryptedAddresses;
    }

    static class Recursive {
        @PersonalData(storedIn = "encrypted")
        Node node;

        String encrypted;
    }

    static class Generic {
        @PersonalData(storedIn = "encrypted")
        Box<String> box;

        String encrypted;
    }

    private final Gdpr gdpr = DefaultGdpr.builder(new FakeSubjectCipher(), new FakeErasureRepository()).build();

    @Test
    void encryptsAndRebuildsRecordValues() {
        Customer customer = new Customer();
        List<Address> addresses = List.of(
                new Address("Main Street", 4, List.of(LocalDate.of(2020, 1, 2))),
                new Address(null, null, List.of()));
        customer.addresses = addresses;

        gdpr.protect(customer, SUBJECT);

        assertThat(customer.addresses).isNull();
        assertThat(customer.encryptedAddresses).startsWith("gdpr:");
        assertThat(gdpr.reveal(customer, SUBJECT).addresses).isEqualTo(addresses);
    }

    @Test
    void rejectsRecursiveAndGenericRecords() {
        assertThatThrownBy(() -> gdpr.validate(Recursive.class)).isInstanceOf(InvalidMappingException.class);
        assertThatThrownBy(() -> gdpr.validate(Generic.class)).isInstanceOf(InvalidMappingException.class);
    }
}
