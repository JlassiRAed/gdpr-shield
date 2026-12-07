package io.github.jlassiraed.gdpr.example;

import io.github.jlassiraed.gdpr.adapter.json.export.application.JsonExportWriter;
import io.github.jlassiraed.gdpr.core.key.domain.SubjectErasedException;
import io.github.jlassiraed.gdpr.core.protection.port.in.Gdpr;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.util.List;
import java.util.UUID;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootApplication
public class PostgresJpaExample {

    public static void main(String[] args) {
        SpringApplication.run(PostgresJpaExample.class, args);
    }

    @Bean
    CommandLineRunner demonstration(
            CustomerRepository customers, JdbcTemplate jdbc, Gdpr gdpr, JsonExportWriter exportWriter) {
        return args -> {
            // Fictitious data.
            UUID id = UUID.randomUUID();
            customers.save(new Customer(id, "jane@example.com", "FR"));

            System.out.println("In the database: "
                    + jdbc.queryForObject("select email from customer where id = ?", String.class, id));
            System.out.println("Read back:       " + customers.findById(id).orElseThrow().email);

            List<String> fingerprints =
                    gdpr.searchFingerprints(SubjectId.DEFAULT_TENANT, Customer.class, "email", "jane@example.com");
            System.out.println("Found by e-mail: " + !customers.findByEmailFingerprintIn(fingerprints).isEmpty());

            System.out.print("Export:          ");
            exportWriter.write(gdpr.export(SubjectId.of(id.toString())), System.out);
            System.out.println();

            gdpr.forget(SubjectId.of(id.toString()));
            try {
                customers.findById(id);
            } catch (SubjectErasedException e) {
                System.out.println("After forget:    " + e.getMessage());
            }
        };
    }
}
