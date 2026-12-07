package io.github.jlassiraed.gdpr.example;

import io.github.jlassiraed.gdpr.adapter.r2dbc.protection.application.ReactiveGdpr;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

@Repository
class CustomerRepository {

    private final DatabaseClient database;
    private final ReactiveGdpr gdpr;

    CustomerRepository(DatabaseClient database, ReactiveGdpr gdpr) {
        this.database = database;
        this.gdpr = gdpr;
    }

    Mono<Void> insert(Customer customer) {
        // protect modifies the object it receives, so a copy keeps the caller's one clear.
        Customer copy = new Customer(customer.id, customer.email);
        return gdpr.protect(copy, SubjectId.of(copy.id))
                .flatMap(encrypted -> database.sql("INSERT INTO customer (id, email) VALUES (:id, :email)")
                        .bind("id", encrypted.id)
                        .bind("email", encrypted.email)
                        .then());
    }

    Mono<Customer> findById(String id) {
        return storedEmail(id)
                .flatMap(email -> gdpr.reveal(new Customer(id, email), SubjectId.of(id)));
    }

    Mono<String> storedEmail(String id) {
        return database.sql("SELECT email FROM customer WHERE id = :id")
                .bind("id", id)
                .map(row -> row.get("email", String.class))
                .one();
    }
}
