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
public class R2dbcExample {

    public static void main(String[] args) {
        SpringApplication.run(R2dbcExample.class, args);
    }

    // A command line program may block; a reactive application composes the publishers instead.
    @Bean
    CommandLineRunner demonstration(CustomerRepository customers, Gdpr gdpr) {
        return args -> {
            // Fictitious data.
            String id = UUID.randomUUID().toString();
            customers.insert(new Customer(id, "jane@example.com")).block();

            System.out.println("In the database: " + customers.storedEmail(id).block());
            System.out.println("Read back:       " + customers.findById(id).block().email);

            gdpr.forget(SubjectId.of(id));
            try {
                customers.findById(id).block();
            } catch (SubjectErasedException e) {
                System.out.println("After forget:    " + e.getMessage());
            }
        };
    }
}
