package io.github.jlassiraed.gdpr.autoconfigure;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Turns the core's access refusals into HTTP answers in a servlet web application. */
@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnClass(RestControllerAdvice.class)
public class GdprWebAutoConfiguration {

    @Bean
    AccessDeniedHandler gdprAccessDeniedHandler() {
        return new AccessDeniedHandler();
    }
}
