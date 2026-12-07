package io.github.jlassiraed.gdpr.core.subject.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.jlassiraed.gdpr.core.subject.domain.BelongsToSubject;
import io.github.jlassiraed.gdpr.core.subject.domain.DataSubjectId;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectResolutionException;
import org.junit.jupiter.api.Test;

class SubjectResolutionTest {

    private final AnnotationDataSubjectResolver resolver = new AnnotationDataSubjectResolver();

    @DataSubjectId("id")
    static class User {
        Object id;

        User(Object id) {
            this.id = id;
        }
    }

    static class Admin extends User {
        Admin() {
            super(7L);
        }
    }

    static class Node {
        @BelongsToSubject Object parent;
    }

    static class TwoOwners {
        @BelongsToSubject User first;
        @BelongsToSubject User second;
    }

    @Test
    void readsTheIdentifierIncludingFromASuperclass() {
        assertThat(resolver.resolve(new Admin())).contains(SubjectId.of("7"));
    }

    @Test
    void followsReferencesToTheOwner() {
        Node child = new Node();
        Node parent = new Node();
        child.parent = parent;
        parent.parent = new User("42");

        assertThat(resolver.resolve(child)).contains(SubjectId.of("42"));
    }

    @Test
    void findsNoOwnerForCyclesMissingValuesOrPlainObjects() {
        Node loop = new Node();
        loop.parent = loop;

        assertThat(resolver.resolve(loop)).isEmpty();
        assertThat(resolver.resolve(new User(null))).isEmpty();
        assertThat(resolver.resolve("text")).isEmpty();
    }

    @Test
    void refusesAmbiguousOrUnstableDeclarations() {
        assertThatThrownBy(() -> resolver.resolve(new TwoOwners()))
                .isInstanceOf(SubjectResolutionException.class);
        assertThatThrownBy(() -> resolver.resolve(new User(new Object())))
                .isInstanceOf(SubjectResolutionException.class);
    }

    @Test
    void contextRestoresThePreviousSubject() {
        SubjectContext context = new SubjectContext();
        SubjectId outer = SubjectId.of("1");

        context.callAs(outer, () -> {
            context.callAs(SubjectId.of("2"), () -> null);
            assertThat(context.resolve("any")).contains(outer);
            return null;
        });

        assertThat(context.current()).isEmpty();
    }

    @DataSubjectId(value = "id", tenant = "organisation")
    record Member(String id, String organisation) {}

    @Test
    void readsTheTenantOfTheOwner() {
        var resolver = new AnnotationDataSubjectResolver();

        assertThat(resolver.resolve(new Member("1", "acme"))).contains(SubjectId.of("1").inTenant("acme"));
        assertThat(resolver.resolve(new Member("1", null))).isEmpty();
    }
}
