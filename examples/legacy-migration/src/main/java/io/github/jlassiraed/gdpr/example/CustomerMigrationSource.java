package io.github.jlassiraed.gdpr.example;

import io.github.jlassiraed.gdpr.core.migration.domain.MigrationCandidate;
import io.github.jlassiraed.gdpr.core.migration.port.out.MigrationSource;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Reads the existing customers by increasing identifier, which is also the cursor. */
@Repository
class CustomerMigrationSource implements MigrationSource {

    private final JdbcClient jdbc;

    CustomerMigrationSource(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public String name() {
        return "customers";
    }

    @Override
    public List<MigrationCandidate> nextBatch(Optional<String> after, int size) {
        return jdbc.sql("SELECT id, email FROM customer WHERE id > ? ORDER BY id FETCH FIRST ? ROWS ONLY")
                .params(after.map(Long::parseLong).orElse(0L), size)
                .query((row, number) -> new MigrationCandidate(Long.toString(row.getLong("id")), read(row)))
                .list();
    }

    @Override
    public void save(Object entity) {
        Customer customer = (Customer) entity;
        jdbc.sql("UPDATE customer SET email = ? WHERE id = ?")
                .params(customer.email, customer.id)
                .update();
    }

    @Override
    public Object reload(String cursor) {
        return jdbc.sql("SELECT id, email FROM customer WHERE id = ?")
                .param(Long.parseLong(cursor))
                .query((row, number) -> read(row))
                .single();
    }

    private static Customer read(ResultSet row) throws SQLException {
        return new Customer(row.getLong("id"), row.getString("email"));
    }
}
