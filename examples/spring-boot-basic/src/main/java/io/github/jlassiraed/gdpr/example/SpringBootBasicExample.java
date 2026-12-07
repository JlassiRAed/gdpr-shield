package io.github.jlassiraed.gdpr.example;

import io.github.jlassiraed.gdpr.core.key.domain.SubjectErasedException;
import io.github.jlassiraed.gdpr.core.protection.port.in.Gdpr;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class SpringBootBasicExample {

    public static void main(String[] args) {
        SpringApplication.run(SpringBootBasicExample.class, args);
    }

    @Bean
    CommandLineRunner demonstration(Gdpr gdpr) {
        return args -> {
            // Fictitious data.
            Customer customer = new Customer(1, "jane@example.com");

            gdpr.protect(customer);
            System.out.println("After protect: " + customer.email);

            gdpr.reveal(customer);
            System.out.println("After reveal:  " + customer.email);

            gdpr.protect(customer);
            gdpr.forget(SubjectId.of("1"));
            try {
                gdpr.reveal(customer);
            } catch (SubjectErasedException e) {
                System.out.println("After forget:  " + e.getMessage());
            }
        };
    }
}
