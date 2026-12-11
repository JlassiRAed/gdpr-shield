package io.github.jlassiraed.gdpr.example;

import io.github.jlassiraed.gdpr.core.key.domain.SubjectErasedException;
import io.github.jlassiraed.gdpr.core.protection.port.in.Gdpr;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import io.github.jlassiraed.gdpr.security.subject.application.AuthenticatedSubject;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Each user reads, writes and erases only their own profile: the identifier comes from the token. */
@RestController
@RequestMapping("/profile")
class ProfileController {

    record ProfileBody(String email) {}

    private final ProfileRepository profiles;
    private final AuthenticatedSubject authenticated;
    private final Gdpr gdpr;

    ProfileController(ProfileRepository profiles, AuthenticatedSubject authenticated, Gdpr gdpr) {
        this.profiles = profiles;
        this.authenticated = authenticated;
        this.gdpr = gdpr;
    }

    @GetMapping
    ResponseEntity<ProfileBody> read() {
        return ResponseEntity.of(profiles.findById(authenticated.require().value())
                // A purged profile has nothing left to decrypt, hence no SubjectErasedException.
                .filter(profile -> profile.email != null)
                .map(profile -> new ProfileBody(profile.email)));
    }

    @PutMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void write(@RequestBody ProfileBody body) {
        SubjectId subject = authenticated.require();
        profiles.save(new Profile(subject.value(), subject.tenant(), body.email()));
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void forget() {
        gdpr.forget(authenticated.require());
    }

    @ExceptionHandler(SubjectErasedException.class)
    @ResponseStatus(HttpStatus.GONE)
    void erased() {
    }
}
