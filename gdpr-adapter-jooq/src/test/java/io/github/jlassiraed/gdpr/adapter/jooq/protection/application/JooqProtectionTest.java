package io.github.jlassiraed.gdpr.adapter.jooq.protection.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.name;

import io.github.jlassiraed.gdpr.core.key.application.EnvelopeSubjectCipher;
import io.github.jlassiraed.gdpr.core.protection.application.DefaultGdpr;
import io.github.jlassiraed.gdpr.core.protection.domain.PersonalData;
import io.github.jlassiraed.gdpr.core.subject.domain.DataSubjectId;
import io.github.jlassiraed.gdpr.crypto.cipher.application.AesGcmCipherEngine;
import io.github.jlassiraed.gdpr.provider.local.erasure.application.InMemoryErasureRepository;
import io.github.jlassiraed.gdpr.provider.local.key.application.InMemorySubjectKeyRepository;
import io.github.jlassiraed.gdpr.provider.local.key.application.LocalKeyManagementProvider;
import org.jooq.DSLContext;
import org.jooq.Record2;
import org.jooq.SQLDialect;
import org.jooq.impl.DSL;
import org.junit.jupiter.api.Test;

class JooqProtectionTest {

    @DataSubjectId("id")
    public static class Customer {
        public Long id;

        @PersonalData
        public String email;
    }

    private final JooqProtection protection = new JooqProtection(DefaultGdpr.builder(new EnvelopeSubjectCipher(
                    new AesGcmCipherEngine(),
                    new LocalKeyManagementProvider(new byte[32]),
                    new InMemorySubjectKeyRepository()),
                    new InMemoryErasureRepository())
            .build());

    @Test
    void writesEncryptedRecordsAndReadsClearObjects() {
        DSLContext jooq = DSL.using(SQLDialect.H2);
        var id = field(name("id"), Long.class);
        var email = field(name("email"), String.class);
        Customer customer = new Customer();
        customer.id = 1L;
        customer.email = "jane@example.com";

        Record2<Long, String> record = protection.write(customer, jooq.newRecord(id, email));

        assertThat(record.get(email)).startsWith("gdpr:");
        assertThat(customer.email).isEqualTo("jane@example.com");
        assertThat(protection.reading(Customer.class).map(record).email).isEqualTo("jane@example.com");
    }
}
