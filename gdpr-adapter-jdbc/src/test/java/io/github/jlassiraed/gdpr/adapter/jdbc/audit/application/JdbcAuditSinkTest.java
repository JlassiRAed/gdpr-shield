package io.github.jlassiraed.gdpr.adapter.jdbc.audit.application;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.jlassiraed.gdpr.core.audit.domain.AuditAction;
import io.github.jlassiraed.gdpr.core.audit.domain.AuditEvent;
import io.github.jlassiraed.gdpr.core.protection.port.out.BlindIndexer;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;

class JdbcAuditSinkTest {

    // Adapters may not depend on gdpr-crypto: a reversible stand-in is enough to check what is stored.
    private static final BlindIndexer INDEXER =
            (context, value) -> List.of("fingerprint(" + new String(value, UTF_8) + ")");

    @Test
    void appendsTheEventWithoutTheSubjectIdentifier() throws SQLException {
        JdbcDataSource dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1"
                + ";INIT=RUNSCRIPT FROM 'classpath:io/github/jlassiraed/gdpr/adapter/jdbc/schema.sql'");

        new JdbcAuditSink(dataSource, INDEXER)
                .record(new AuditEvent(Instant.now(), AuditAction.FORGET, SubjectId.of("jane@example.com"), "", true));

        try (Connection connection = dataSource.getConnection();
                Statement select = connection.createStatement();
                ResultSet row = select.executeQuery("SELECT action, subject_id, successful FROM gdpr_audit")) {
            assertThat(row.next()).isTrue();
            assertThat(row.getString("action")).isEqualTo("FORGET");
            assertThat(row.getString("subject_id")).isEqualTo("fingerprint(jane@example.com)");
            assertThat(row.getBoolean("successful")).isTrue();
        }
    }
}
