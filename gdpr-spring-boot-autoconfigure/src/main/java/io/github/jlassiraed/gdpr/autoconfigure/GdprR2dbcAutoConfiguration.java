package io.github.jlassiraed.gdpr.autoconfigure;

import io.github.jlassiraed.gdpr.adapter.r2dbc.key.application.R2dbcSubjectKeyRepository;
import io.github.jlassiraed.gdpr.adapter.r2dbc.protection.application.ReactiveGdpr;
import io.github.jlassiraed.gdpr.core.key.port.out.SubjectKeyRepository;
import io.github.jlassiraed.gdpr.core.protection.port.in.Gdpr;
import io.r2dbc.spi.ConnectionFactory;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;

/** Stores the keys through R2DBC and offers a non-blocking facade. */
@AutoConfiguration(
        before = GdprAutoConfiguration.class,
        after = {GdprJpaAutoConfiguration.class, GdprJdbcAutoConfiguration.class, GdprMongoAutoConfiguration.class},
        afterName = "org.springframework.boot.r2dbc.autoconfigure.R2dbcAutoConfiguration")
@ConditionalOnClass({ConnectionFactory.class, R2dbcSubjectKeyRepository.class})
@ConditionalOnBean(ConnectionFactory.class)
public class GdprR2dbcAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    SubjectKeyRepository subjectKeyRepository(ConnectionFactory connections) {
        return new R2dbcSubjectKeyRepository(connections);
    }

    @Bean
    @ConditionalOnMissingBean
    ReactiveGdpr reactiveGdpr(Gdpr gdpr) {
        return new ReactiveGdpr(gdpr);
    }
}
