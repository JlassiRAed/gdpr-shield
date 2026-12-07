package io.github.jlassiraed.gdpr.security.subject.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectResolutionException;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;

class AuthenticatedSubjectTest {

    private final AuthenticatedSubject subject = new AuthenticatedSubject(Map.of("https://issuer.test", "acme"));

    @AfterEach
    void logOut() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void combinesTheSubjectAndTheTenantOfTheIssuer() {
        logIn("https://issuer.test");

        assertThat(subject.require()).isEqualTo(SubjectId.of("42").inTenant("acme"));
    }

    @Test
    void ignoresAnUnknownIssuer() {
        logIn("https://other.test");

        assertThat(subject.current()).isEmpty();
    }

    @Test
    void failsWhenNobodyIsLoggedIn() {
        assertThatThrownBy(subject::require).isInstanceOf(SubjectResolutionException.class);
    }

    private static void logIn(String issuer) {
        Jwt token = Jwt.withTokenValue("token").header("alg", "none").issuer(issuer).subject("42").build();
        var authentication = new TestingAuthenticationToken(token, null);
        authentication.setAuthenticated(true);
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }
}
