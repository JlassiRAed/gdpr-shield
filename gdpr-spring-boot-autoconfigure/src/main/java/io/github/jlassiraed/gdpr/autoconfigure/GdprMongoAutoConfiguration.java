package io.github.jlassiraed.gdpr.autoconfigure;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import io.github.jlassiraed.gdpr.core.erasure.port.out.ErasureRepository;
import io.github.jlassiraed.gdpr.adapter.mongodb.erasure.application.MongoErasureRepository;
import io.github.jlassiraed.gdpr.adapter.mongodb.erasure.application.MongoFingerprintErasure;
import java.util.List;
import org.springframework.beans.factory.BeanFactory;
import org.springframework.data.mongodb.core.MongoOperations;
import org.springframework.data.mongodb.core.mapping.Document;
import io.github.jlassiraed.gdpr.adapter.mongodb.key.application.MongoSubjectKeyRepository;
import io.github.jlassiraed.gdpr.adapter.mongodb.protection.application.GdprMongoCallbacks;
import io.github.jlassiraed.gdpr.core.key.port.out.SubjectKeyRepository;
import io.github.jlassiraed.gdpr.core.protection.port.in.Gdpr;
import io.github.jlassiraed.gdpr.core.retention.port.out.RetentionHold;
import io.github.jlassiraed.gdpr.adapter.mongodb.erasure.application.MongoErasedDataPurge;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.data.mongodb.MongoDatabaseFactory;
import org.springframework.data.mongodb.core.convert.MongoConverter;

/**
 * Protects the Spring Data MongoDB documents of the application and stores the subject keys in the
 * same database, unless another repository is already provided.
 */
@AutoConfiguration(
        before = GdprAutoConfiguration.class,
        after = {GdprJpaAutoConfiguration.class, GdprJdbcAutoConfiguration.class},
        afterName = "org.springframework.boot.data.mongodb.autoconfigure.DataMongoAutoConfiguration")
@ConditionalOnClass({MongoDatabaseFactory.class, GdprMongoCallbacks.class})
@ConditionalOnBean(MongoDatabaseFactory.class)
public class GdprMongoAutoConfiguration {

    @Bean
    @ConditionalOnProperty(name = "gdpr.mongodb.enabled", havingValue = "true", matchIfMissing = true)
    GdprMongoCallbacks gdprMongoCallbacks(ObjectProvider<Gdpr> gdpr, ObjectProvider<MongoConverter> converter) {
        return new GdprMongoCallbacks(gdpr::getObject, converter::getObject);
    }

    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnProperty(
            name = "gdpr.mongodb.erase-fingerprints", havingValue = "true", matchIfMissing = true)
    MongoFingerprintErasure mongoFingerprintErasure(
            ObjectProvider<MongoOperations> mongo, BeanFactory beanFactory) {
        return new MongoFingerprintErasure(mongo.getObject(), () -> documentTypes(beanFactory));
    }

    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnProperty(name = "gdpr.purge.enabled", havingValue = "true")
    MongoErasedDataPurge mongoErasedDataPurge(
            ObjectProvider<MongoOperations> mongo, BeanFactory beanFactory, ObjectProvider<RetentionHold> holds) {
        return new MongoErasedDataPurge(
                mongo.getObject(), () -> documentTypes(beanFactory), holds.orderedStream().toList());
    }

    // Only @Document classes: embedded classes have no collection of their own to clean.
    private static List<Class<?>> documentTypes(BeanFactory beanFactory) {
        return ApplicationClasses.of(beanFactory)
                .filter(type -> type.isAnnotationPresent(Document.class))
                .toList();
    }

    @Bean
    @ConditionalOnMissingBean
    ErasureRepository erasureRepository(MongoDatabaseFactory databaseFactory) {
        return new MongoErasureRepository(databaseFactory.getMongoDatabase());
    }

    @Bean
    @ConditionalOnMissingBean
    SubjectKeyRepository subjectKeyRepository(MongoDatabaseFactory databaseFactory) {
        return new MongoSubjectKeyRepository(databaseFactory.getMongoDatabase());
    }
}
