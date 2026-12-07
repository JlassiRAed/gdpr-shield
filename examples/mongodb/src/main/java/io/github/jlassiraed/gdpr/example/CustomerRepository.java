package io.github.jlassiraed.gdpr.example;

import org.springframework.data.mongodb.repository.MongoRepository;

interface CustomerRepository extends MongoRepository<Customer, String> {}
