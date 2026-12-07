package io.github.jlassiraed.gdpr.provider.local.key.application;

import io.github.jlassiraed.gdpr.core.key.port.out.SubjectKeyRepository;
import io.github.jlassiraed.gdpr.core.key.port.out.SubjectKeyRepositoryContract;

class InMemorySubjectKeyRepositoryTest extends SubjectKeyRepositoryContract {

    @Override
    protected SubjectKeyRepository newRepository() {
        return new InMemorySubjectKeyRepository();
    }
}
