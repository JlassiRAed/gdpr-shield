package io.github.jlassiraed.gdpr.adapter.jdbc.audit.application;

import static java.nio.charset.StandardCharsets.UTF_8;

import io.github.jlassiraed.gdpr.core.StorageException;
import io.github.jlassiraed.gdpr.core.audit.domain.AuditEvent;
import io.github.jlassiraed.gdpr.core.audit.port.out.AuditSink;
import io.github.jlassiraed.gdpr.core.protection.port.out.BlindIndexer;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Objects;
import javax.sql.DataSource;

/**
 * Appends the events to the table {@code gdpr_audit}, each on its own committed connection.
 *
 * <p>The column {@code subject_id} holds a keyed fingerprint of the subject identifier, never the
 * identifier itself: the table outlives erasures. To find the events of a subject, search for all of
 * its fingerprints, which also covers the former blind index keys.
 */
public final class JdbcAuditSink implements AuditSink {

    private static final String INSERT = "INSERT INTO gdpr_audit"
            + " (occurred_at, action, tenant, subject_id, data_type, successful) VALUES (?, ?, ?, ?, ?, ?)";

    private static final String SUBJECT_CONTEXT = "audit.subject";

    private final DataSource dataSource;
    private final BlindIndexer indexer;

    public JdbcAuditSink(DataSource dataSource, BlindIndexer indexer) {
        this.dataSource = Objects.requireNonNull(dataSource);
        this.indexer = Objects.requireNonNull(indexer);
    }

    /** @return the fingerprints under which the events of this subject are stored, current key first */
    public List<String> subjectFingerprints(SubjectId subjectId) {
        return indexer.fingerprints(
                subjectId.tenant() + '\0' + SUBJECT_CONTEXT, subjectId.value().getBytes(UTF_8));
    }

    @Override
    public void record(AuditEvent event) {
        try (Connection connection = dataSource.getConnection();
                PreparedStatement insert = connection.prepareStatement(INSERT)) {
            connection.setAutoCommit(true);
            insert.setObject(1, OffsetDateTime.ofInstant(event.at(), ZoneOffset.UTC));
            insert.setString(2, event.action().name());
            insert.setString(3, event.subjectId().tenant());
            insert.setString(4, subjectFingerprints(event.subjectId()).getFirst());
            insert.setString(5, event.dataType());
            insert.setBoolean(6, event.successful());
            insert.executeUpdate();
        } catch (SQLException e) {
            // The cause is dropped: database messages often quote the subject identifier.
            throw new StorageException("Cannot record the audit event: SQL state " + e.getSQLState());
        }
    }
}
