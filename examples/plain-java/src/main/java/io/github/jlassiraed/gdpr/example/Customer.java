package io.github.jlassiraed.gdpr.example;

import io.github.jlassiraed.gdpr.core.protection.domain.DataCategory;
import io.github.jlassiraed.gdpr.core.protection.domain.PersonalData;
import io.github.jlassiraed.gdpr.core.subject.domain.DataSubjectId;
import java.time.LocalDate;
import java.util.List;

@DataSubjectId("id")
final class Customer {

    final long id;

    @PersonalData(category = DataCategory.NAME)
    String fullName;

    @PersonalData(category = DataCategory.EMAIL)
    String email;

    @PersonalData(storedIn = "encryptedBirthDate")
    LocalDate birthDate;

    String encryptedBirthDate;

    @PersonalData(category = DataCategory.PHONE, storedIn = "encryptedPhones")
    List<String> phones;

    String encryptedPhones;

    Customer(long id, String fullName, String email, LocalDate birthDate, List<String> phones) {
        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.birthDate = birthDate;
        this.phones = phones;
    }

    @Override
    public String toString() {
        return """
                  id                 = %d
                  fullName           = %s
                  email              = %s
                  birthDate          = %s
                  encryptedBirthDate = %s
                  phones             = %s
                  encryptedPhones    = %s"""
                .formatted(id, fullName, email, birthDate, encryptedBirthDate, phones, encryptedPhones);
    }
}
