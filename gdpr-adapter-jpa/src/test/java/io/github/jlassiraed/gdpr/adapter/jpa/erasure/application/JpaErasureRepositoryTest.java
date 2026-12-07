package io.github.jlassiraed.gdpr.adapter.jpa.erasure.application;

import io.github.jlassiraed.gdpr.adapter.jpa.TestDatabase;
import io.github.jlassiraed.gdpr.adapter.jpa.erasure.domain.ErasureEntity;
import io.github.jlassiraed.gdpr.core.erasure.port.out.ErasureRepository;
import io.github.jlassiraed.gdpr.core.erasure.port.out.ErasureRepositoryContract;
import jakarta.persistence.EntityManagerFactory;
import org.junit.jupiter.api.AfterEach;

class JpaErasureRepositoryTest extends ErasureRepositoryContract {

    private EntityManagerFactory entityManagerFactory;

    @Override
    protected ErasureRepository newRepository() {
        entityManagerFactory = TestDatabase.create(null, ErasureEntity.class);
        return new JpaErasureRepository(entityManagerFactory);
    }

    @AfterEach
    void closeDatabase() {
        entityManagerFactory.close();
    }
}
