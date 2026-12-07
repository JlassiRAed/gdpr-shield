package io.github.jlassiraed.gdpr.example;

import io.github.jlassiraed.gdpr.core.protection.domain.DataCategory;
import io.github.jlassiraed.gdpr.core.protection.domain.PersonalData;
import io.github.jlassiraed.gdpr.core.subject.domain.DataSubjectId;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.util.UUID;

// The identifier is assigned by the application: the owner must be known before the insert.
@Entity
@DataSubjectId("id")
class Customer {

    @Id
    UUID id;

    // Encrypted values are longer than clear ones: the column must be wide enough.
    @PersonalData(category = DataCategory.EMAIL, indexedIn = "emailFingerprint")
    @Column(length = 512)
    String email;

    // Allows finding a customer by e-mail without decrypting anything.
    String emailFingerprint;

    String country;

    protected Customer() {
    }

    Customer(UUID id, String email, String country) {
        this.id = id;
        this.email = email;
        this.country = country;
    }
}
