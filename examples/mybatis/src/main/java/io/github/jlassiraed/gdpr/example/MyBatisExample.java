package io.github.jlassiraed.gdpr.example;

import io.github.jlassiraed.gdpr.core.protection.port.in.Gdpr;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.util.UUID;
import org.mybatis.spring.MyBatisSystemException;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.core.NestedExceptionUtils;

@SpringBootApplication
public class MyBatisExample {

    public static void main(String[] args) {
        SpringApplication.run(MyBatisExample.class, args);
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
            } catch (MyBatisSystemException e) {
                // MyBatis wraps what is thrown while it reads: the cause tells why.
                Throwable cause = NestedExceptionUtils.getMostSpecificCause(e);
                System.out.println("After forget:    " + cause.getMessage());
            }
        };
    }
}
