package com.college.events.repository;

import com.college.events.model.EventRegistration;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EventRegistrationRepository extends JpaRepository<EventRegistration, Long> {
    Optional<EventRegistration> findByStudentIdAndEventId(Long studentId, Long eventId);
    boolean existsByStudentIdAndEventId(Long studentId, Long eventId);
    List<EventRegistration> findByStudentId(Long studentId);
    List<EventRegistration> findByStudentIdOrderByRegistrationDateDesc(Long studentId);
    List<EventRegistration> findByEventId(Long eventId);
    List<EventRegistration> findByEventIdOrderByRegistrationDateAsc(Long eventId);
    /** Waitlist in first-come-first-served order. */
    List<EventRegistration> findByEventIdAndStatusOrderByRegistrationDateAscIdAsc(
            Long eventId, EventRegistration.RegistrationStatus status);
    long countByEventIdAndStatus(Long eventId, EventRegistration.RegistrationStatus status);
}
