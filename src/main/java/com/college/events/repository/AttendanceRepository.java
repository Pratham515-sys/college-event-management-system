package com.college.events.repository;

import com.college.events.model.Attendance;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {
    Optional<Attendance> findByEventRegistrationId(Long registrationId);
    List<Attendance> findByEventRegistrationEventId(Long eventId);
    boolean existsByEventRegistrationId(Long registrationId);
    long countByEventRegistrationEventIdAndStatus(Long eventId, Attendance.AttendanceStatus status);
}
