package io.github.jlassiraed.gdpr.example;

import org.springframework.data.jpa.repository.JpaRepository;

interface ProfileRepository extends JpaRepository<Profile, String> {}
