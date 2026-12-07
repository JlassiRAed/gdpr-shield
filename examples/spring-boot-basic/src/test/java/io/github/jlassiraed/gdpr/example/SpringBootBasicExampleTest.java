package io.github.jlassiraed.gdpr.example;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.jlassiraed.gdpr.core.protection.port.in.Gdpr;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class SpringBootBasicExampleTest {

    @Autowired
    Gdpr gdpr;

    @Test
    void protectsAndReveals() {
        Customer customer = new Customer(2, "john@example.com");

        gdpr.protect(customer);
        assertThat(customer.email).startsWith("gdpr:");

        gdpr.reveal(customer);
        assertThat(customer.email).isEqualTo("john@example.com");
    }
}
