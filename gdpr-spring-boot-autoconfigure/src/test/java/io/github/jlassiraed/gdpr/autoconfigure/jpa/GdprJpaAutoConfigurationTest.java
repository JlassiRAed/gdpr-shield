package io.github.jlassiraed.gdpr.autoconfigure.jpa;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.jlassiraed.gdpr.adapter.jpa.key.application.JpaSubjectKeyRepository;
import io.github.jlassiraed.gdpr.autoconfigure.GdprAutoConfiguration;
import io.github.jlassiraed.gdpr.autoconfigure.GdprJpaAutoConfiguration;
import io.github.jlassiraed.gdpr.core.key.port.out.SubjectKeyRepository;
import io.github.jlassiraed.gdpr.provider.local.key.application.InMemorySubjectKeyRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import java.util.Base64;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurationPackage;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration;
import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

class GdprJpaAutoConfigurationTest {

    @Configuration(proxyBeanMethods = false)
    @AutoConfigurationPackage(basePackageClasses = Account.class)
    static class Application {}

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(
                    DataSourceAutoConfiguration.class,
                    HibernateJpaAutoConfiguration.class,
                    GdprJpaAutoConfiguration.class,
                    GdprAutoConfiguration.class))
            .withUserConfiguration(Application.class)
            .withPropertyValues(
                    "gdpr.local.key-encryption-key=" + Base64.getEncoder().encodeToString(new byte[32]),
                    "spring.datasource.url=jdbc:h2:mem:" + UUID.randomUUID(),
                    "spring.jpa.hibernate.ddl-auto=create-drop");

    @Test
    void protectsEntitiesAndStoresTheKeysInTheDatabase() {
        runner.run(context -> {
            EntityManagerFactory factory = context.getBean(EntityManagerFactory.class);

            persist(factory, new Account(1, "jane@example.com"));

            assertThat(context.getBean(SubjectKeyRepository.class)).isInstanceOf(JpaSubjectKeyRepository.class);
            assertThat((String) query(factory, "select email from account")).startsWith("gdpr:");
            assertThat(query(factory, "select count(*) from gdpr_subject_key")).isEqualTo(1L);
        });
    }

    @Test
    void leavesTheKeyRepositoryOfTheApplicationInPlace() {
        runner.withBean(SubjectKeyRepository.class, InMemorySubjectKeyRepository::new)
                .run(context -> assertThat(context.getBean(SubjectKeyRepository.class))
                        .isInstanceOf(InMemorySubjectKeyRepository.class));
    }

    private static void persist(EntityManagerFactory factory, Object entity) {
        try (EntityManager em = factory.createEntityManager()) {
            em.getTransaction().begin();
            em.persist(entity);
            em.getTransaction().commit();
        }
    }

    private static Object query(EntityManagerFactory factory, String sql) {
        try (EntityManager em = factory.createEntityManager()) {
            return em.createNativeQuery(sql).getSingleResult();
        }
    }
}
