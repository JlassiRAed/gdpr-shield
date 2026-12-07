package io.github.jlassiraed.gdpr.adapter.mongodb.erasure.application;

import io.github.jlassiraed.gdpr.adapter.mongodb.TestMongo;
import io.github.jlassiraed.gdpr.core.erasure.port.out.ErasureRepository;
import io.github.jlassiraed.gdpr.core.erasure.port.out.ErasureRepositoryContract;
import org.junit.jupiter.api.AfterEach;

class MongoErasureRepositoryTest extends ErasureRepositoryContract {

    private final TestMongo mongo = new TestMongo();

    @Override
    protected ErasureRepository newRepository() {
        return new MongoErasureRepository(mongo.client().getDatabase("test"));
    }

    @AfterEach
    void stopServer() {
        mongo.close();
    }
}
