package io.github.jlassiraed.gdpr.core.subject.domain;

/**
 * Identifies the person who owns some data, within a tenant.
 *
 * <p>Create with {@code SubjectId.of("42")} or {@code SubjectId.of("42").inTenant("acme")}.
 *
 * <p>Use an opaque technical identifier, never an email or a name: the erasure records keep it after
 * the subject was erased.
 */
public record SubjectId(String tenant, String value) {

    public static final String DEFAULT_TENANT = "default";

    public SubjectId {
        requireText(tenant, "tenant");
        requireText(value, "subject identifier");
    }

    public static SubjectId of(String value) {
        return new SubjectId(DEFAULT_TENANT, value);
    }

    public SubjectId inTenant(String otherTenant) {
        return new SubjectId(otherTenant, value);
    }

    /** The identifier is masked because it may itself be personal data, such as an email. */
    @Override
    public String toString() {
        return "SubjectId[tenant=" + tenant + ", value=***]";
    }

    private static void requireText(String text, String name) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("The " + name + " must not be blank");
        }
    }
}
