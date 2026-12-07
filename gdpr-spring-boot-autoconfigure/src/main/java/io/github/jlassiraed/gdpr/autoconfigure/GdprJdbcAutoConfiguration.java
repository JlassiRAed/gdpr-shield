package io.github.jlassiraed.gdpr.autoconfigure;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import io.github.jlassiraed.gdpr.adapter.jdbc.audit.application.JdbcAuditSink;
import io.github.jlassiraed.gdpr.core.erasure.port.out.ErasureRepository;
import io.github.jlassiraed.gdpr.adapter.jdbc.erasure.application.JdbcErasureRepository;
import io.github.jlassiraed.gdpr.adapter.jdbc.key.application.JdbcSubjectKeyRepository;
import io.github.jlassiraed.gdpr.core.key.port.out.SubjectKeyRepository;
import javax.sql.DataSource;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;

/** Stores the subject keys with JDBC, unless JPA or the application already provides a repository. */
@AutoConfiguration(
        before = GdprAutoConfiguration.class,
        after = GdprJpaAutoConfiguration.class,
        afterName = "org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration")
@ConditionalOnClass(JdbcSubjectKeyRepository.class)
@ConditionalOnBean(DataSource.class)
public class GdprJdbcAutoConfiguration {

    @Bean
    @ConditionalOnProperty(name = "gdpr.audit.jdbc", havingValue = "true")
    JdbcAuditSink jdbcAuditSink(DataSource dataSource) {
        return new JdbcAuditSink(dataSource);
    }

    @Bean
    @ConditionalOnMissingBean
    ErasureRepository erasureRepository(DataSource dataSource) {
        return new JdbcErasureRepository(dataSource);
    }

    @Bean
    @ConditionalOnMissingBean
    SubjectKeyRepository subjectKeyRepository(DataSource dataSource) {
        return new JdbcSubjectKeyRepository(dataSource);
    }
}
