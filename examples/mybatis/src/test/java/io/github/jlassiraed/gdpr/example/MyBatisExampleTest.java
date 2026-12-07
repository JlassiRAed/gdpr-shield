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

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:example",
        "spring.datasource.username=sa",
        "spring.datasource.password="})
class MyBatisExampleTest {

    @Autowired
    CustomerRepository customers;

    @Autowired
    Gdpr gdpr;

    @Test
    void storesTheEmailEncryptedAndReadsItBack() {
        String id = UUID.randomUUID().toString();

        customers.insert(new Customer(id, "john@example.com"));

        assertThat(customers.storedEmail(id)).startsWith("gdpr:");
        assertThat(customers.findById(id).orElseThrow().email).isEqualTo("john@example.com");
    }

    @Test
    void cannotReadACustomerOnceForgotten() {
        String id = UUID.randomUUID().toString();
        customers.insert(new Customer(id, "john@example.com"));

        gdpr.forget(SubjectId.of(id));

        assertThatThrownBy(() -> customers.findById(id)).hasRootCauseInstanceOf(SubjectErasedException.class);
    }
}
