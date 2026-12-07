package io.github.jlassiraed.gdpr.adapter.jdbc.erasure.application;

import io.github.jlassiraed.gdpr.core.erasure.port.out.ErasureRepository;
import io.github.jlassiraed.gdpr.core.erasure.port.out.ErasureRepositoryContract;
import java.util.UUID;
import org.h2.jdbcx.JdbcDataSource;

class JdbcErasureRepositoryTest extends ErasureRepositoryContract {

    @Override
    protected ErasureRepository newRepository() {
        JdbcDataSource dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1"
                + ";INIT=RUNSCRIPT FROM 'classpath:io/github/jlassiraed/gdpr/adapter/jdbc/schema.sql'");
        return new JdbcErasureRepository(dataSource);
    }
}
