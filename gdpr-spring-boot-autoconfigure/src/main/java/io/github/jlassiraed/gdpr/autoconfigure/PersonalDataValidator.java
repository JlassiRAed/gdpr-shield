package io.github.jlassiraed.gdpr.autoconfigure;

import io.github.jlassiraed.gdpr.core.protection.port.in.Gdpr;
import java.util.stream.Stream;
import org.springframework.beans.factory.BeanFactory;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.boot.autoconfigure.AutoConfigurationPackages;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.util.ClassUtils;

/** Validates every class with personal data found in the packages of the application. */
final class PersonalDataValidator implements SmartInitializingSingleton {

    private final Gdpr gdpr;
    private final BeanFactory beanFactory;

    PersonalDataValidator(Gdpr gdpr, BeanFactory beanFactory) {
        this.gdpr = gdpr;
        this.beanFactory = beanFactory;
    }

    @Override
    public void afterSingletonsInstantiated() {
        if (!AutoConfigurationPackages.has(beanFactory)) {
            return;
        }
        var scanner = new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter((reader, readerFactory) -> true);
        AutoConfigurationPackages.get(beanFactory).stream()
                .flatMap(basePackage -> scanner.findCandidateComponents(basePackage).stream())
                .map(BeanDefinition::getBeanClassName)
                .flatMap(PersonalDataValidator::load)
                .filter(gdpr::hasPersonalData)
                .forEach(gdpr::validate);
    }

    // A class referring to an absent optional library cannot be instantiated, so holds no data.
    private static Stream<Class<?>> load(String className) {
        try {
            Class<?> type = ClassUtils.forName(className, null);
            type.getDeclaredFields();
            return Stream.of(type);
        } catch (ClassNotFoundException | LinkageError e) {
            return Stream.empty();
        }
    }
}
