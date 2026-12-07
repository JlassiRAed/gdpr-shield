package io.github.jlassiraed.gdpr.example;

import io.github.jlassiraed.gdpr.core.protection.port.in.Gdpr;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Plain SQL: the application encrypts before writing and decrypts after reading. */
@Repository
class CustomerRepository {

    private final JdbcClient jdbc;
    private final Gdpr gdpr;

    CustomerRepository(JdbcClient jdbc, Gdpr gdpr) {
        this.jdbc = jdbc;
        this.gdpr = gdpr;
    }

    void insert(Customer customer) {
        // protect modifies the object it receives, so a copy keeps the caller's one clear.
        Customer encrypted = gdpr.protect(new Customer(customer.id, customer.email));
        jdbc.sql("INSERT INTO customer (id, email) VALUES (?, ?)")
                .params(encrypted.id, encrypted.email)
                .update();
    }

    Optional<Customer> findById(String id) {
        return jdbc.sql("SELECT id, email FROM customer WHERE id = ?")
                .param(id)
                .query((row, number) -> new Customer(row.getString("id"), row.getString("email")))
                .optional()
                .map(gdpr::reveal);
    }

    String storedEmail(String id) {
        return jdbc.sql("SELECT email FROM customer WHERE id = ?").param(id).query(String.class).single();
    }
}
