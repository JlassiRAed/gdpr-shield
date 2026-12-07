package io.github.jlassiraed.gdpr.example;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import io.github.jlassiraed.gdpr.core.key.domain.SubjectErasedException;
import io.github.jlassiraed.gdpr.core.protection.port.in.Gdpr;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class PlainJavaExampleTest {

    @Test
    void protectsRevealsAndForgets() {
        Gdpr gdpr = PlainJavaExample.createGdpr();
        SubjectId subjectId = SubjectId.of("1");
        LocalDate birthDate = LocalDate.of(1990, 5, 17);
        Customer customer = new Customer(
                1, "Jane Example", "jane@example.com", birthDate, List.of("+33 1 00 00 00 00"));

        gdpr.reveal(gdpr.protect(customer, subjectId), subjectId);

        assertEquals("jane@example.com", customer.email);
        assertEquals(birthDate, customer.birthDate);

        gdpr.protect(customer, subjectId);
        gdpr.forget(subjectId);

        assertThrows(SubjectErasedException.class, () -> gdpr.reveal(customer, subjectId));
    }
}
