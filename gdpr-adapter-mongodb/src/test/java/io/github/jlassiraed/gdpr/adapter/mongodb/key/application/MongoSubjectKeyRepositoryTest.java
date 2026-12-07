package io.github.jlassiraed.gdpr.adapter.mongodb.key.application;

import io.github.jlassiraed.gdpr.adapter.mongodb.TestMongo;
import io.github.jlassiraed.gdpr.core.key.port.out.SubjectKeyRepository;
import io.github.jlassiraed.gdpr.core.key.port.out.SubjectKeyRepositoryContract;
import org.junit.jupiter.api.AfterEach;

class MongoSubjectKeyRepositoryTest extends SubjectKeyRepositoryContract {

    private final TestMongo mongo = new TestMongo();

    @Override
    protected SubjectKeyRepository newRepository() {
        return new MongoSubjectKeyRepository(mongo.client().getDatabase("test"));
    }

    @AfterEach
    void stopServer() {
        mongo.close();
    }
}
