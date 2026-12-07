package io.github.jlassiraed.gdpr.example;

import io.github.jlassiraed.gdpr.core.key.domain.SubjectErasedException;
import io.github.jlassiraed.gdpr.core.protection.port.in.Gdpr;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.util.UUID;
import org.bson.Document;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.data.mongodb.core.MongoTemplate;

@SpringBootApplication
public class MongoDbExample {

    public static void main(String[] args) {
        SpringApplication.run(MongoDbExample.class, args);
    }

    @Bean
    CommandLineRunner demonstration(CustomerRepository customers, MongoTemplate mongo, Gdpr gdpr) {
        return args -> {
            // Fictitious data.
            String id = UUID.randomUUID().toString();
            customers.save(new Customer(id, "jane@example.com"));

            System.out.println("In the database: " + mongo.getCollection("customer").find(new Document("_id", id)).first().getString("email"));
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
