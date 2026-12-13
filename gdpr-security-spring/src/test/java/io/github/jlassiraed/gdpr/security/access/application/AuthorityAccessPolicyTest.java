package io.github.jlassiraed.gdpr.security.access.application;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.jlassiraed.gdpr.core.access.domain.AccessDeniedException;
import io.github.jlassiraed.gdpr.core.access.domain.GuardedOperation;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

class AuthorityAccessPolicyTest {

    private final AuthorityAccessPolicy policy = new AuthorityAccessPolicy("ERASE", "EXPORT");

    @AfterEach
    void logOut() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void refusesAnOperationWithoutItsAuthority() {
        logIn("EXPORT");

        assertThatThrownBy(() -> policy.check(GuardedOperation.ERASURE)).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void allowsItWithTheAuthority() {
        logIn("ERASE");

        assertThatCode(() -> policy.check(GuardedOperation.ERASURE)).doesNotThrowAnyException();
    }

    @Test
    void refusesCallsWithoutAnAuthenticatedUser() {
        assertThatThrownBy(() -> policy.check(GuardedOperation.EXPORT)).isInstanceOf(AccessDeniedException.class);
    }

    private static void logIn(String authority) {
        var authentication = new TestingAuthenticationToken("operator", null, authority);
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }
}
