package io.github.jlassiraed.gdpr.example;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.jlassiraed.gdpr.core.key.domain.SubjectErasedException;
import io.github.jlassiraed.gdpr.core.protection.port.in.Gdpr;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.bson.Document;
import org.springframework.data.mongodb.core.MongoTemplate;
import de.bwaldvogel.mongo.MongoServer;
import de.bwaldvogel.mongo.backend.memory.MemoryBackend;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest
class MongoDbExampleTest {

    private static final MongoServer SERVER = new MongoServer(new MemoryBackend());
    private static final String URI = SERVER.bindAndGetConnectionString() + "/example";

    @DynamicPropertySource
    static void useTheInMemoryServer(DynamicPropertyRegistry registry) {
        registry.add("spring.mongodb.uri", () -> URI);
    }

    @Autowired
    CustomerRepository customers;

    @Autowired
    Gdpr gdpr;

    @Autowired
    MongoTemplate mongo;

    @Test
    void storesTheEmailEncryptedAndReadsItBack() {
        String id = UUID.randomUUID().toString();

        customers.save(new Customer(id, "john@example.com"));

        assertThat(mongo.getCollection("customer").find(new Document("_id", id)).first().getString("email")).startsWith("gdpr:");
        assertThat(customers.findById(id).orElseThrow().email).isEqualTo("john@example.com");
    }

    @Test
    void cannotReadACustomerOnceForgotten() {
        String id = UUID.randomUUID().toString();
        customers.save(new Customer(id, "john@example.com"));

        gdpr.forget(SubjectId.of(id));

        assertThatThrownBy(() -> customers.findById(id)).isInstanceOf(SubjectErasedException.class);
    }
}
