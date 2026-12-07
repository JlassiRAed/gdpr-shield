package io.github.jlassiraed.gdpr.autoconfigure;

import io.github.jlassiraed.gdpr.security.subject.application.AuthenticatedSubject;
import java.util.stream.Collectors;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * Exposes the subject of the current JWT. It is not a {@code DataSubjectResolver}: the person logged
 * in does not necessarily own the data being handled.
 */
@AutoConfiguration
@ConditionalOnClass({Jwt.class, AuthenticatedSubject.class})
@ConditionalOnProperty("gdpr.security.issuers[0].uri")
@EnableConfigurationProperties(GdprProperties.class)
public class GdprSecurityAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    AuthenticatedSubject authenticatedSubject(GdprProperties properties) {
        return new AuthenticatedSubject(properties.security().issuers().stream()
                .collect(Collectors.toMap(
                        GdprProperties.Security.Issuer::uri, GdprProperties.Security.Issuer::tenant)));
    }
}
