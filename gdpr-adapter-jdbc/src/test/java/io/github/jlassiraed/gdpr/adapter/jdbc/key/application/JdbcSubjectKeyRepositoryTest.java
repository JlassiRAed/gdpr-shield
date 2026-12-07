package io.github.jlassiraed.gdpr.adapter.jdbc.key.application;

import io.github.jlassiraed.gdpr.core.key.port.out.SubjectKeyRepository;
import io.github.jlassiraed.gdpr.core.key.port.out.SubjectKeyRepositoryContract;
import java.util.UUID;
import org.h2.jdbcx.JdbcDataSource;

class JdbcSubjectKeyRepositoryTest extends SubjectKeyRepositoryContract {

    @Override
    protected SubjectKeyRepository newRepository() {
        JdbcDataSource dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1"
                + ";INIT=RUNSCRIPT FROM 'classpath:io/github/jlassiraed/gdpr/adapter/jdbc/schema.sql'");
        return new JdbcSubjectKeyRepository(dataSource);
    }
}
