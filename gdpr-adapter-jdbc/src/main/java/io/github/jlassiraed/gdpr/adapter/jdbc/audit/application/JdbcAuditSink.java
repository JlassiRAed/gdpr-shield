package io.github.jlassiraed.gdpr.adapter.jdbc.audit.application;

import io.github.jlassiraed.gdpr.core.StorageException;
import io.github.jlassiraed.gdpr.core.audit.domain.AuditEvent;
import io.github.jlassiraed.gdpr.core.audit.port.out.AuditSink;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Objects;
import javax.sql.DataSource;

/** Appends the events to the table {@code gdpr_audit}, each on its own committed connection. */
public final class JdbcAuditSink implements AuditSink {

    private static final String INSERT = "INSERT INTO gdpr_audit"
            + " (occurred_at, action, tenant, subject_id, data_type, successful) VALUES (?, ?, ?, ?, ?, ?)";

    private final DataSource dataSource;

    public JdbcAuditSink(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource);
    }

    @Override
    public void record(AuditEvent event) {
        try (Connection connection = dataSource.getConnection();
                PreparedStatement insert = connection.prepareStatement(INSERT)) {
            connection.setAutoCommit(true);
            insert.setObject(1, OffsetDateTime.ofInstant(event.at(), ZoneOffset.UTC));
            insert.setString(2, event.action().name());
            insert.setString(3, event.subjectId().tenant());
            insert.setString(4, event.subjectId().value());
            insert.setString(5, event.dataType());
            insert.setBoolean(6, event.successful());
            insert.executeUpdate();
        } catch (SQLException e) {
            // The cause is dropped: database messages often quote the subject identifier.
            throw new StorageException("Cannot record the audit event: SQL state " + e.getSQLState());
        }
    }
}
