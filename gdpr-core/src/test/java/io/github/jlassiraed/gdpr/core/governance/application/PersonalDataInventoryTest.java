package io.github.jlassiraed.gdpr.core.governance.application;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.jlassiraed.gdpr.core.protection.domain.PersonalData;
import io.github.jlassiraed.gdpr.core.protection.domain.RetentionPeriod;
import java.time.Period;
import org.junit.jupiter.api.Test;

class PersonalDataInventoryTest {

    static class Customer {
        @PersonalData(purpose = "billing")
        @RetentionPeriod("P3Y")
        String email;
        String homeAddress;
        String language;
    }

    @Test
    void listsDeclaredFieldsAndSuspectedOnes() {
        var report = PersonalDataInventory.of(Customer.class);

        assertThat(report.declared()).singleElement().satisfies(field -> {
            assertThat(field.purpose()).isEqualTo("billing");
            assertThat(field.retention()).contains(Period.ofYears(3));
        });
        assertThat(report.suspected()).containsExactly("Customer.homeAddress");
    }
}
