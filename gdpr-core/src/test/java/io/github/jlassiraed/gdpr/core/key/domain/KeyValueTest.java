package io.github.jlassiraed.gdpr.core.key.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import org.junit.jupiter.api.Test;

class KeyValueTest {

    @Test
    void dataKeyCannotBeAlteredFromOutside() {
        byte[] source = {1, 2, 3};
        DataKey key = new DataKey(source);

        source[0] = 9;
        key.bytes()[1] = 9;

        assertThat(key.bytes()).containsExactly(1, 2, 3);
    }

    @Test
    void wrappedKeyCannotBeAlteredFromOutside() {
        byte[] source = {1, 2, 3};
        WrappedKey wrapped = new WrappedKey(source);

        source[0] = 9;
        wrapped.bytes()[1] = 9;

        assertThat(wrapped.bytes()).containsExactly(1, 2, 3);
    }

    @Test
    void wrappedKeysWithSameContentAreEqual() {
        assertThat(new WrappedKey(new byte[] {1}))
                .isEqualTo(new WrappedKey(new byte[] {1}))
                .hasSameHashCodeAs(new WrappedKey(new byte[] {1}));
    }

    @Test
    void keysDoNotExposeContentInText() {
        assertThat(new DataKey(new byte[] {42}).toString()).doesNotContain("42");
        assertThat(new WrappedKey(new byte[] {42}).toString()).doesNotContain("42");
    }

    @Test
    void rejectsEmptyKeys() {
        assertThatIllegalArgumentException().isThrownBy(() -> new DataKey(new byte[0]));
        assertThatIllegalArgumentException().isThrownBy(() -> new WrappedKey(new byte[0]));
    }
}
