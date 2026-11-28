package com.college.events.repository;

import com.college.events.model.EventImage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EventImageRepository extends JpaRepository<EventImage, Long> {
    List<EventImage> findByEventId(Long eventId);
    List<EventImage> findByEventIdOrderByUploadedAtAsc(Long eventId);
    Optional<EventImage> findFirstByEventIdOrderByUploadedAtAsc(Long eventId);
    void deleteByEventId(Long eventId);
}
