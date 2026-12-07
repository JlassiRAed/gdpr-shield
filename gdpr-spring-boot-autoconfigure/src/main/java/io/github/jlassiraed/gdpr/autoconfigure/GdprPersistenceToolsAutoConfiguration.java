package io.github.jlassiraed.gdpr.autoconfigure;

import io.github.jlassiraed.gdpr.adapter.jooq.protection.application.JooqProtection;
import io.github.jlassiraed.gdpr.adapter.mybatis.protection.application.GdprMyBatisInterceptor;
import io.github.jlassiraed.gdpr.core.protection.port.in.Gdpr;
import org.apache.ibatis.plugin.Interceptor;
import org.jooq.DSLContext;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** MyBatis and jOOQ support, each only if its library is present. */
@AutoConfiguration(after = GdprAutoConfiguration.class)
public class GdprPersistenceToolsAutoConfiguration {

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnClass({Interceptor.class, GdprMyBatisInterceptor.class})
    static class MyBatis {

        @Bean
        @ConditionalOnMissingBean
        GdprMyBatisInterceptor gdprMyBatisInterceptor(Gdpr gdpr) {
            return new GdprMyBatisInterceptor(gdpr);
        }
    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnClass({DSLContext.class, JooqProtection.class})
    static class Jooq {

        @Bean
        @ConditionalOnMissingBean
        JooqProtection jooqProtection(Gdpr gdpr) {
            return new JooqProtection(gdpr);
        }
    }
}
