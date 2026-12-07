package io.github.jlassiraed.gdpr.example;

import io.github.jlassiraed.gdpr.core.key.domain.SubjectErasedException;
import io.github.jlassiraed.gdpr.core.protection.port.in.Gdpr;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.util.UUID;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class PostgresJdbcExample {

    public static void main(String[] args) {
        SpringApplication.run(PostgresJdbcExample.class, args);
    }

    @Bean
    CommandLineRunner demonstration(CustomerRepository customers, Gdpr gdpr) {
        return args -> {
            // Fictitious data.
            String id = UUID.randomUUID().toString();
            customers.insert(new Customer(id, "jane@example.com"));

            System.out.println("In the database: " + customers.storedEmail(id));
            System.out.println("Read back:       " + customers.findById(id).orElseThrow().email);

            gdpr.forget(SubjectId.of(id));
            try {
                customers.findById(id);
            } catch (SubjectErasedException e) {
                System.out.println("After forget:    " + e.getMessage());
            }
        };
    }
}
