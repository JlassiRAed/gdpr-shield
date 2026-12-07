package io.github.jlassiraed.gdpr.autoconfigure.jpa;

import io.github.jlassiraed.gdpr.core.protection.domain.PersonalData;
import io.github.jlassiraed.gdpr.core.subject.domain.DataSubjectId;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "account")
@DataSubjectId("id")
public class Account {

    @Id
    Long id;

    @PersonalData
    @Column(length = 512)
    String email;

    protected Account() {
    }

    Account(long id, String email) {
        this.id = id;
        this.email = email;
    }
}
