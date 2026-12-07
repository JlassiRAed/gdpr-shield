package io.github.jlassiraed.gdpr.adapter.jdbc.audit.application;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.jlassiraed.gdpr.core.audit.domain.AuditAction;
import io.github.jlassiraed.gdpr.core.audit.domain.AuditEvent;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.UUID;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;

class JdbcAuditSinkTest {

    @Test
    void appendsTheEvent() throws SQLException {
        JdbcDataSource dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1"
                + ";INIT=RUNSCRIPT FROM 'classpath:io/github/jlassiraed/gdpr/adapter/jdbc/schema.sql'");

        new JdbcAuditSink(dataSource)
                .record(new AuditEvent(Instant.now(), AuditAction.FORGET, SubjectId.of("1"), "", true));

        try (Connection connection = dataSource.getConnection();
                Statement select = connection.createStatement();
                ResultSet row = select.executeQuery("SELECT action, successful FROM gdpr_audit")) {
            assertThat(row.next()).isTrue();
            assertThat(row.getString("action")).isEqualTo("FORGET");
            assertThat(row.getBoolean("successful")).isTrue();
        }
    }
}
