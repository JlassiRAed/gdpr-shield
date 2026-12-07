package io.github.jlassiraed.gdpr.security.access.application;

import io.github.jlassiraed.gdpr.core.access.domain.GuardedOperation;
import io.github.jlassiraed.gdpr.core.access.port.out.AccessPolicy;
import java.util.Objects;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Requires an authority of the authenticated user to erase or export. Calls made without an
 * authenticated user, such as batch jobs, are refused too: give them an authentication.
 *
 * <p>Refusals are Spring Security's {@link AccessDeniedException}, so that the application answers
 * them as any other denied access, with a 403 for instance.
 */
public final class AuthorityAccessPolicy implements AccessPolicy {

    private final String erasureAuthority;
    private final String exportAuthority;

    public AuthorityAccessPolicy(String erasureAuthority, String exportAuthority) {
        this.erasureAuthority = Objects.requireNonNull(erasureAuthority);
        this.exportAuthority = Objects.requireNonNull(exportAuthority);
    }

    @Override
    public void check(GuardedOperation operation) {
        String required = switch (operation) {
            case ERASURE -> erasureAuthority;
            case EXPORT -> exportAuthority;
        };
        if (!isGranted(required)) {
            throw new AccessDeniedException("Missing authority " + required);
        }
    }

    private static boolean isGranted(String authority) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null
                && authentication.isAuthenticated()
                && authentication.getAuthorities().stream()
                        .anyMatch(held -> authority.equals(held.getAuthority()));
    }
}
