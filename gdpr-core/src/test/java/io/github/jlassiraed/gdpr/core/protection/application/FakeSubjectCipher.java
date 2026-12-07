package io.github.jlassiraed.gdpr.core.protection.application;

import io.github.jlassiraed.gdpr.core.CryptoException;
import io.github.jlassiraed.gdpr.core.key.domain.SubjectErasedException;
import io.github.jlassiraed.gdpr.core.key.port.out.SubjectCipher;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/** Not encryption: tags the data with its owner, which is enough to test the use cases. */
public final class FakeSubjectCipher implements SubjectCipher {

    private final Set<SubjectId> erased = new HashSet<>();

    @Override
    public byte[] encrypt(byte[] plaintext, SubjectId subjectId) {
        requireNotErased(subjectId);
        return ByteBuffer.allocate(Integer.BYTES + plaintext.length)
                .putInt(subjectId.hashCode())
                .put(plaintext)
                .array();
    }

    @Override
    public byte[] decrypt(byte[] encrypted, SubjectId subjectId) {
        requireNotErased(subjectId);
        if (ByteBuffer.wrap(encrypted).getInt() != subjectId.hashCode()) {
            throw new CryptoException("Wrong subject");
        }
        return Arrays.copyOfRange(encrypted, Integer.BYTES, encrypted.length);
    }

    @Override
    public void destroyKey(SubjectId subjectId) {
        erased.add(subjectId);
    }

    private void requireNotErased(SubjectId subjectId) {
        if (erased.contains(subjectId)) {
            throw new SubjectErasedException();
        }
    }
}
