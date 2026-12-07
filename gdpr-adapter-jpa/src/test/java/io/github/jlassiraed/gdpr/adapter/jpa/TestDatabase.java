package io.github.jlassiraed.gdpr.adapter.jpa;

import jakarta.persistence.EntityManagerFactory;
import java.util.UUID;
import org.hibernate.cfg.AvailableSettings;
import org.hibernate.jpa.HibernatePersistenceConfiguration;
import org.hibernate.jpa.boot.spi.IntegratorProvider;

/** An empty H2 database, private to each call. */
public final class TestDatabase {

    private TestDatabase() {
    }

    public static EntityManagerFactory create(IntegratorProvider integrators, Class<?>... entities) {
        HibernatePersistenceConfiguration configuration = new HibernatePersistenceConfiguration("test")
                .jdbcUrl("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1")
                .jdbcUsername("sa")
                .jdbcPassword("")
                .property(AvailableSettings.HBM2DDL_AUTO, "create-drop")
                .property(AvailableSettings.POOL_SIZE, 30)
                .property(AvailableSettings.GENERATE_STATISTICS, true);
        for (Class<?> entity : entities) {
            configuration.managedClass(entity);
        }
        if (integrators != null) {
            configuration.property("hibernate.integrator_provider", integrators);
        }
        return configuration.createEntityManagerFactory();
    }
}
