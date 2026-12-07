package io.github.jlassiraed.gdpr.security.subject.application;

import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectResolutionException;
import java.util.Map;
import java.util.Optional;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * The data subject authenticated by a JWT: its {@code sub}, within the tenant configured for its
 * issuer. Tokens of other issuers are ignored, since two issuers may give the same {@code sub} to two
 * different people.
 *
 * <p>The token must already have been verified by Spring Security. Use this identifier only where the
 * data really belongs to the person logged in.
 */
public final class AuthenticatedSubject {

    private final Map<String, String> tenantsByIssuer;

    public AuthenticatedSubject(Map<String, String> tenantsByIssuer) {
        this.tenantsByIssuer = Map.copyOf(tenantsByIssuer);
    }

    public Optional<SubjectId> current() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null
                || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof Jwt token)) {
            return Optional.empty();
        }
        return Optional.ofNullable(token.getClaimAsString("iss"))
                .map(tenantsByIssuer::get)
                .filter(tenant -> token.getSubject() != null)
                .map(tenant -> SubjectId.of(token.getSubject()).inTenant(tenant));
    }

    /** @throws SubjectResolutionException if no trusted token identifies a subject */
    public SubjectId require() {
        return current().orElseThrow(
                () -> new SubjectResolutionException("No authenticated data subject from a trusted issuer"));
    }
}
