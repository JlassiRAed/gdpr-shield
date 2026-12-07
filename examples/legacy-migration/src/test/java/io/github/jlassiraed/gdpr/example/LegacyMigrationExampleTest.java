package io.github.jlassiraed.gdpr.example;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:example",
        "spring.datasource.username=sa",
        "spring.datasource.password="})
class LegacyMigrationExampleTest {

    @Autowired
    JdbcClient jdbc;

    // The demonstration runs at start-up: the legacy rows must be encrypted once it is over.
    @Test
    void leavesNoClearEmail() {
        assertThat(jdbc.sql("SELECT email FROM customer").query(String.class).list())
                .hasSize(2)
                .allMatch(email -> email.startsWith("gdpr:"));
    }
}
