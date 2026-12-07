package io.github.jlassiraed.gdpr.example;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.jlassiraed.gdpr.core.key.domain.SubjectErasedException;
import io.github.jlassiraed.gdpr.core.protection.port.in.Gdpr;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:example",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"})
class PostgresJpaExampleTest {

    @Autowired
    CustomerRepository customers;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    Gdpr gdpr;

    @Test
    void storesTheEmailEncryptedAndReadsItBack() {
        UUID id = UUID.randomUUID();

        customers.save(new Customer(id, "john@example.com", "FR"));

        assertThat(jdbc.queryForObject("select email from customer where id = ?", String.class, id))
                .startsWith("gdpr:");
        assertThat(customers.findById(id).orElseThrow().email).isEqualTo("john@example.com");
    }

    @Test
    void cannotReadACustomerOnceForgotten() {
        UUID id = UUID.randomUUID();
        customers.save(new Customer(id, "john@example.com", "FR"));

        gdpr.forget(SubjectId.of(id.toString()));

        assertThatThrownBy(() -> customers.findById(id)).isInstanceOf(SubjectErasedException.class);
    }

    @Test
    void findsACustomerByEmailAndExportsTheirData() {
        UUID id = UUID.randomUUID();
        customers.save(new Customer(id, "search@example.com", "FR"));

        var fingerprints =
                gdpr.searchFingerprints(SubjectId.DEFAULT_TENANT, Customer.class, "email", "search@example.com");

        assertThat(customers.findByEmailFingerprintIn(fingerprints)).extracting(found -> found.id).containsExactly(id);
        assertThat(gdpr.export(SubjectId.of(id.toString())))
                .singleElement()
                .satisfies(record -> assertThat(record.data()).containsEntry("email", "search@example.com"));
    }
}
