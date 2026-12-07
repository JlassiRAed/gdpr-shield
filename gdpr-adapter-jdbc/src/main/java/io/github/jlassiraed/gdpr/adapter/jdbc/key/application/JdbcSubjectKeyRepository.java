package io.github.jlassiraed.gdpr.adapter.jdbc.key.application;

import io.github.jlassiraed.gdpr.core.KeyManagementException;
import io.github.jlassiraed.gdpr.core.key.domain.SubjectErasedException;
import io.github.jlassiraed.gdpr.core.key.domain.WrappedKey;
import io.github.jlassiraed.gdpr.core.key.port.out.RotatableKeyRepository;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import javax.sql.DataSource;

/**
 * Stores the keys in the table {@code gdpr_subject_key}, created by
 * {@code io/github/jlassiraed/gdpr/adapter/jdbc/schema.sql}. Every statement runs on its own
 * auto-committed connection, so that a key survives a rollback of the caller's transaction.
 */
public final class JdbcSubjectKeyRepository implements RotatableKeyRepository {

    private static final String SELECT =
            "SELECT wrapped_key, erased FROM gdpr_subject_key WHERE tenant = ? AND subject_id = ?";
    private static final String INSERT =
            "INSERT INTO gdpr_subject_key (tenant, subject_id, wrapped_key, erased) VALUES (?, ?, ?, ?)";
    private static final String ERASE =
            "UPDATE gdpr_subject_key SET wrapped_key = NULL, erased = TRUE WHERE tenant = ? AND subject_id = ?";

    private static final String PAGE = "SELECT tenant, subject_id FROM gdpr_subject_key WHERE erased = FALSE"
            + " AND (tenant > ? OR (tenant = ? AND subject_id > ?)) ORDER BY tenant, subject_id";
    private static final String REPLACE = "UPDATE gdpr_subject_key SET wrapped_key = ?"
            + " WHERE tenant = ? AND subject_id = ? AND erased = FALSE AND wrapped_key = ?";

    private final DataSource dataSource;

    public JdbcSubjectKeyRepository(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource);
    }

    @Override
    public Optional<WrappedKey> find(SubjectId subjectId) {
        return withConnection(connection -> {
            try (PreparedStatement select = prepare(connection, SELECT, subjectId);
                    ResultSet row = select.executeQuery()) {
                if (!row.next()) {
                    return Optional.empty();
                }
                if (row.getBoolean("erased")) {
                    throw new SubjectErasedException();
                }
                return Optional.of(new WrappedKey(row.getBytes("wrapped_key")));
            }
        });
    }

    @Override
    public WrappedKey saveIfAbsent(SubjectId subjectId, WrappedKey candidate) {
        Optional<WrappedKey> existing = find(subjectId);
        if (existing.isPresent()) {
            return existing.get();
        }
        try {
            insert(subjectId, candidate.bytes(), false);
            return candidate;
        } catch (KeyManagementException insertFailed) {
            // The primary key arbitrates concurrent callers: the loser reads the winner's key.
            return find(subjectId).orElseThrow(() -> insertFailed);
        }
    }

    @Override
    public void destroy(SubjectId subjectId) {
        if (erase(subjectId)) {
            return;
        }
        try {
            insert(subjectId, null, true);
        } catch (KeyManagementException insertFailed) {
            // A concurrent call inserted the row in between: it must still be erased.
            if (!erase(subjectId)) {
                throw insertFailed;
            }
        }
    }

    @Override
    public List<SubjectId> findSubjectsWithKey(Optional<SubjectId> after, int limit) {
        // Tenants and identifiers are never blank, so empty strings sort before all of them.
        String tenant = after.map(SubjectId::tenant).orElse("");
        String value = after.map(SubjectId::value).orElse("");
        return withConnection(connection -> {
            try (PreparedStatement select = connection.prepareStatement(PAGE)) {
                select.setString(1, tenant);
                select.setString(2, tenant);
                select.setString(3, value);
                select.setMaxRows(limit);
                try (ResultSet rows = select.executeQuery()) {
                    List<SubjectId> subjects = new ArrayList<>();
                    while (rows.next()) {
                        subjects.add(new SubjectId(rows.getString("tenant"), rows.getString("subject_id")));
                    }
                    return subjects;
                }
            }
        });
    }

    @Override
    public boolean replace(SubjectId subjectId, WrappedKey expected, WrappedKey replacement) {
        return withConnection(connection -> {
            try (PreparedStatement update = connection.prepareStatement(REPLACE)) {
                update.setBytes(1, replacement.bytes());
                update.setString(2, subjectId.tenant());
                update.setString(3, subjectId.value());
                update.setBytes(4, expected.bytes());
                return update.executeUpdate() > 0;
            }
        });
    }

    private boolean erase(SubjectId subjectId) {
        return withConnection(connection -> {
            try (PreparedStatement update = prepare(connection, ERASE, subjectId)) {
                return update.executeUpdate() > 0;
            }
        });
    }

    private void insert(SubjectId subjectId, byte[] wrappedKey, boolean erased) {
        withConnection(connection -> {
            try (PreparedStatement insert = prepare(connection, INSERT, subjectId)) {
                insert.setBytes(3, wrappedKey);
                insert.setBoolean(4, erased);
                return insert.executeUpdate();
            }
        });
    }

    // Every statement starts with the same two parameters.
    private static PreparedStatement prepare(Connection connection, String sql, SubjectId subjectId)
            throws SQLException {
        PreparedStatement statement = connection.prepareStatement(sql);
        statement.setString(1, subjectId.tenant());
        statement.setString(2, subjectId.value());
        return statement;
    }

    private <T> T withConnection(SqlWork<T> work) {
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(true);
            return work.apply(connection);
        } catch (SQLException e) {
            // The cause is dropped: database messages often quote the subject identifier.
            throw new KeyManagementException(
                    "Cannot access the subject keys: SQL state " + e.getSQLState(), null);
        }
    }

    @FunctionalInterface
    private interface SqlWork<T> {
        T apply(Connection connection) throws SQLException;
    }
}
