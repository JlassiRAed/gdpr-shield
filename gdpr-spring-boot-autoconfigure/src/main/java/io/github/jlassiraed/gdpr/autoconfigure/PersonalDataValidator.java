package io.github.jlassiraed.gdpr.autoconfigure;

import io.github.jlassiraed.gdpr.core.protection.port.in.Gdpr;
import org.springframework.beans.factory.BeanFactory;
import org.springframework.beans.factory.SmartInitializingSingleton;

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
        ApplicationClasses.of(beanFactory)
                .filter(gdpr::hasPersonalData)
                .forEach(gdpr::validate);
    }
}
