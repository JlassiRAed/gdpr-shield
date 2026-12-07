package io.github.jlassiraed.gdpr.autoconfigure.invalid;

import io.github.jlassiraed.gdpr.core.protection.domain.PersonalData;

public class InvalidCustomer {

    @PersonalData
    private int age;
}
