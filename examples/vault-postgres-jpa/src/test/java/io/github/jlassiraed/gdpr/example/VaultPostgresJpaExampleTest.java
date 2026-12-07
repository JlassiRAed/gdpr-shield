package io.github.jlassiraed.gdpr.example;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.jlassiraed.gdpr.core.key.domain.SubjectErasedException;
import io.github.jlassiraed.gdpr.core.protection.port.in.Gdpr;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import io.github.jlassiraed.gdpr.provider.vault.key.application.FakeVault;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:example",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"})
class VaultPostgresJpaExampleTest {

    private static final FakeVault VAULT = new FakeVault();

    @DynamicPropertySource
    static void useTheFakeVault(DynamicPropertyRegistry registry) {
        registry.add("gdpr.vault.address", VAULT::address);
        registry.add("gdpr.vault.token", () -> "test-token");
    }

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
}
