package io.github.jlassiraed.gdpr.autoconfigure;

import io.github.jlassiraed.gdpr.adapter.jpa.erasure.application.JpaErasureRepository;
import io.github.jlassiraed.gdpr.adapter.jpa.erasure.application.JpaSubjectRecordStore;
import io.github.jlassiraed.gdpr.adapter.jpa.erasure.domain.ErasureEntity;
import io.github.jlassiraed.gdpr.adapter.jpa.key.application.JpaSubjectKeyRepository;
import io.github.jlassiraed.gdpr.adapter.jpa.key.domain.SubjectKeyEntity;
import io.github.jlassiraed.gdpr.adapter.jpa.protection.application.GdprIntegrator;
import io.github.jlassiraed.gdpr.adapter.jpa.subject.application.HibernateReferenceAccess;
import io.github.jlassiraed.gdpr.core.erasure.application.ErasedValuesPurge;
import io.github.jlassiraed.gdpr.core.erasure.application.FingerprintErasure;
import io.github.jlassiraed.gdpr.core.erasure.port.out.ErasedDataPurge;
import io.github.jlassiraed.gdpr.core.erasure.port.out.ErasureRepository;
import io.github.jlassiraed.gdpr.core.erasure.port.out.ErasureStep;
import io.github.jlassiraed.gdpr.core.facade.port.in.Gdpr;
import io.github.jlassiraed.gdpr.core.key.port.out.SubjectKeyRepository;
import io.github.jlassiraed.gdpr.core.retention.port.out.RetentionHold;
import io.github.jlassiraed.gdpr.core.subject.port.out.ReferenceAccess;
import jakarta.persistence.EntityManagerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.support.BeanDefinitionRegistry;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigurationPackages;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.ImportBeanDefinitionRegistrar;
import org.springframework.core.type.AnnotationMetadata;

/**
 * Stores the subject keys in the application database and protects its JPA entities. Applies
 * only when the application uses Hibernate, and runs before {@link GdprAutoConfiguration} so that
 * the database replaces the in-memory key repository.
 *
 * <p>An application declaring its own {@code @EntityScan} must also scan the package of
 * {@link SubjectKeyEntity}.
 */
@AutoConfiguration(before = GdprAutoConfiguration.class, after = HibernateJpaAutoConfiguration.class)
@ConditionalOnClass({EntityManagerFactory.class, GdprIntegrator.class, HibernatePropertiesCustomizer.class})
@ConditionalOnBean(EntityManagerFactory.class)
@Import(GdprJpaAutoConfiguration.KeyEntityRegistrar.class)
public class GdprJpaAutoConfiguration {

    // Gdpr is resolved on first use: it needs the key repository, which needs the factory being built.
    @Bean
    @ConditionalOnProperty(name = "gdpr.jpa.enabled", havingValue = "true", matchIfMissing = true)
    HibernatePropertiesCustomizer gdprHibernateCustomizer(ObjectProvider<Gdpr> gdpr) {
        return properties -> properties.put("hibernate.integrator_provider", GdprIntegrator.provider(gdpr::getObject));
    }

    // Matched by name: the MongoDB configuration declares beans of the same types.
    @Bean
    @ConditionalOnMissingBean(name = "jpaFingerprintErasure")
    @ConditionalOnProperty(name = "gdpr.jpa.erase-fingerprints", havingValue = "true", matchIfMissing = true)
    ErasureStep jpaFingerprintErasure(EntityManagerFactory entityManagerFactory) {
        return new FingerprintErasure("jpa-fingerprints", new JpaSubjectRecordStore(entityManagerFactory));
    }

    @Bean
    @ConditionalOnMissingBean(name = "jpaErasedDataPurge")
    @ConditionalOnProperty(name = "gdpr.purge.enabled", havingValue = "true")
    ErasedDataPurge jpaErasedDataPurge(
            EntityManagerFactory entityManagerFactory, ObjectProvider<RetentionHold> holds) {
        return new ErasedValuesPurge(new JpaSubjectRecordStore(entityManagerFactory), holds.orderedStream().toList());
    }

    @Bean
    @ConditionalOnMissingBean
    ReferenceAccess referenceAccess() {
        return new HibernateReferenceAccess();
    }

    @Bean
    @ConditionalOnMissingBean
    ErasureRepository erasureRepository(EntityManagerFactory entityManagerFactory) {
        return new JpaErasureRepository(entityManagerFactory);
    }

    @Bean
    @ConditionalOnMissingBean
    SubjectKeyRepository subjectKeyRepository(EntityManagerFactory entityManagerFactory) {
        return new JpaSubjectKeyRepository(entityManagerFactory);
    }

    /** Makes the entity of the key table part of the packages scanned for the application's entities. */
    static class KeyEntityRegistrar implements ImportBeanDefinitionRegistrar {
        @Override
        public void registerBeanDefinitions(AnnotationMetadata importingClassMetadata, BeanDefinitionRegistry registry) {
            AutoConfigurationPackages.register(
                    registry, SubjectKeyEntity.class.getPackageName(), ErasureEntity.class.getPackageName());
        }
    }
}
