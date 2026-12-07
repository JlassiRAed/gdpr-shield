package io.github.jlassiraed.gdpr.autoconfigure;

import io.github.jlassiraed.gdpr.core.access.port.out.AccessPolicy;
import io.github.jlassiraed.gdpr.security.access.application.AuthorityAccessPolicy;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.security.core.context.SecurityContextHolder;

/** Restricts erasure and export, once their authorities are configured. */
@AutoConfiguration(before = GdprAutoConfiguration.class)
@ConditionalOnClass({SecurityContextHolder.class, AuthorityAccessPolicy.class})
@ConditionalOnProperty({"gdpr.security.erasure-authority", "gdpr.security.export-authority"})
@EnableConfigurationProperties(GdprProperties.class)
public class GdprAccessAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    AccessPolicy accessPolicy(GdprProperties properties) {
        GdprProperties.Security security = properties.security();
        return new AuthorityAccessPolicy(security.erasureAuthority(), security.exportAuthority());
    }
}
