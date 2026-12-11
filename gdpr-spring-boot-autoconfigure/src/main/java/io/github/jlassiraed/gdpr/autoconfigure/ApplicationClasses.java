package io.github.jlassiraed.gdpr.autoconfigure;

import java.util.stream.Stream;
import org.springframework.beans.factory.BeanFactory;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.boot.autoconfigure.AutoConfigurationPackages;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.util.ClassUtils;

/** The classes found in the packages of the application. */
final class ApplicationClasses {

    private ApplicationClasses() {}

    static Stream<Class<?>> of(BeanFactory beanFactory) {
        if (!AutoConfigurationPackages.has(beanFactory)) {
            return Stream.empty();
        }
        var scanner = new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter((reader, readerFactory) -> true);
        return AutoConfigurationPackages.get(beanFactory).stream()
                .flatMap(basePackage -> scanner.findCandidateComponents(basePackage).stream())
                .map(BeanDefinition::getBeanClassName)
                .flatMap(ApplicationClasses::load);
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
