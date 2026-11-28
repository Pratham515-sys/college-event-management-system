package com.college.events.repository;

import com.college.events.model.Certificate;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CertificateRepository extends JpaRepository<Certificate, Long> {
    Optional<Certificate> findByEventRegistrationId(Long registrationId);
    Optional<Certificate> findByCertificateNumber(String certificateNumber);
    List<Certificate> findByEventRegistrationStudentId(Long studentId);
    boolean existsByEventRegistrationId(Long registrationId);
    List<Certificate> findByEventRegistrationEventId(Long eventId);
}
