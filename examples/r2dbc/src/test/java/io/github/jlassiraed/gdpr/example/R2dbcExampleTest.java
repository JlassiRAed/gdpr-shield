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
        "spring.r2dbc.url=r2dbc:h2:mem:///example?options=DB_CLOSE_DELAY=-1",
        "spring.r2dbc.username=sa",
        "spring.r2dbc.password="})
class R2dbcExampleTest {

    @Autowired
    CustomerRepository customers;

    @Autowired
    Gdpr gdpr;

    @Test
    void storesTheEmailEncryptedAndForgetsIt() {
        String id = UUID.randomUUID().toString();
        customers.insert(new Customer(id, "john@example.com")).block();

        assertThat(customers.storedEmail(id).block()).startsWith("gdpr:");
        assertThat(customers.findById(id).block().email).isEqualTo("john@example.com");

        gdpr.forget(SubjectId.of(id));

        assertThatThrownBy(() -> customers.findById(id).block()).isInstanceOf(SubjectErasedException.class);
    }
}
