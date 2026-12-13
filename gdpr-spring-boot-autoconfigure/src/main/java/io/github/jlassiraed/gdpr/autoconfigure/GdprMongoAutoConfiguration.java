package io.github.jlassiraed.gdpr.autoconfigure;

import io.github.jlassiraed.gdpr.adapter.mongodb.erasure.application.MongoErasureRepository;
import io.github.jlassiraed.gdpr.adapter.mongodb.erasure.application.MongoSubjectRecordStore;
import io.github.jlassiraed.gdpr.adapter.mongodb.key.application.MongoSubjectKeyRepository;
import io.github.jlassiraed.gdpr.adapter.mongodb.protection.application.GdprMongoCallbacks;
import io.github.jlassiraed.gdpr.core.erasure.application.ErasedValuesPurge;
import io.github.jlassiraed.gdpr.core.erasure.application.FingerprintErasure;
import io.github.jlassiraed.gdpr.core.erasure.port.out.ErasedDataPurge;
import io.github.jlassiraed.gdpr.core.erasure.port.out.ErasureRepository;
import io.github.jlassiraed.gdpr.core.erasure.port.out.ErasureStep;
import io.github.jlassiraed.gdpr.core.facade.port.in.Gdpr;
import io.github.jlassiraed.gdpr.core.key.port.out.SubjectKeyRepository;
import io.github.jlassiraed.gdpr.core.retention.port.out.RetentionHold;
import java.util.List;
import org.springframework.beans.factory.BeanFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.data.mongodb.MongoDatabaseFactory;
import org.springframework.data.mongodb.core.MongoOperations;
import org.springframework.data.mongodb.core.convert.MongoConverter;
import org.springframework.data.mongodb.core.mapping.Document;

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

    // Matched by name: the JPA configuration declares beans of the same types.
    @Bean
    @ConditionalOnMissingBean(name = "mongoFingerprintErasure")
    @ConditionalOnProperty(
            name = "gdpr.mongodb.erase-fingerprints", havingValue = "true", matchIfMissing = true)
    ErasureStep mongoFingerprintErasure(ObjectProvider<MongoOperations> mongo, BeanFactory beanFactory) {
        return new FingerprintErasure("mongodb-fingerprints", documents(mongo, beanFactory));
    }

    @Bean
    @ConditionalOnMissingBean(name = "mongoErasedDataPurge")
    @ConditionalOnProperty(name = "gdpr.purge.enabled", havingValue = "true")
    ErasedDataPurge mongoErasedDataPurge(
            ObjectProvider<MongoOperations> mongo, BeanFactory beanFactory, ObjectProvider<RetentionHold> holds) {
        return new ErasedValuesPurge(documents(mongo, beanFactory), holds.orderedStream().toList());
    }

    private static MongoSubjectRecordStore documents(ObjectProvider<MongoOperations> mongo, BeanFactory beanFactory) {
        return new MongoSubjectRecordStore(mongo.getObject(), () -> documentTypes(beanFactory));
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
