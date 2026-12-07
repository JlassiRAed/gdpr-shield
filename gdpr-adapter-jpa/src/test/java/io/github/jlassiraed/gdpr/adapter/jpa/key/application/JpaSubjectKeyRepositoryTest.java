package io.github.jlassiraed.gdpr.adapter.jpa.key.application;

import io.github.jlassiraed.gdpr.adapter.jpa.TestDatabase;
import io.github.jlassiraed.gdpr.adapter.jpa.key.domain.SubjectKeyEntity;
import io.github.jlassiraed.gdpr.core.key.port.out.SubjectKeyRepository;
import io.github.jlassiraed.gdpr.core.key.port.out.SubjectKeyRepositoryContract;
import jakarta.persistence.EntityManagerFactory;
import org.junit.jupiter.api.AfterEach;

class JpaSubjectKeyRepositoryTest extends SubjectKeyRepositoryContract {

    private EntityManagerFactory entityManagerFactory;

    @Override
    protected SubjectKeyRepository newRepository() {
        entityManagerFactory = TestDatabase.create(null, SubjectKeyEntity.class);
        return new JpaSubjectKeyRepository(entityManagerFactory);
    }

    @AfterEach
    void closeDatabase() {
        entityManagerFactory.close();
    }
}
