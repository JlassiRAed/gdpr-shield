package io.github.jlassiraed.gdpr.provider.local.erasure.application;

import io.github.jlassiraed.gdpr.core.erasure.port.out.ErasureRepository;
import io.github.jlassiraed.gdpr.core.erasure.port.out.ErasureRepositoryContract;

class InMemoryErasureRepositoryTest extends ErasureRepositoryContract {

    @Override
    protected ErasureRepository newRepository() {
        return new InMemoryErasureRepository();
    }
}
