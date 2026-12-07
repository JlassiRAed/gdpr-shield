package io.github.jlassiraed.gdpr.example;

import io.github.jlassiraed.gdpr.core.migration.application.Migration;
import io.github.jlassiraed.gdpr.core.protection.port.in.Gdpr;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class LegacyMigrationExample {

    private static final int BATCH_SIZE = 100;

    public static void main(String[] args) {
        SpringApplication.run(LegacyMigrationExample.class, args);
    }

    @Bean
    Migration migration(Gdpr gdpr, JdbcCheckpoint checkpoint) {
        return new Migration(gdpr, checkpoint, BATCH_SIZE);
    }

    @Bean
    CommandLineRunner demonstration(Migration migration, CustomerMigrationSource customers) {
        return args -> {
            System.out.println("Before:    " + migration.scan(customers));
            System.out.println("Migration: " + migration.migrate(customers));
            System.out.println("After:     " + migration.scan(customers));
        };
    }
}
