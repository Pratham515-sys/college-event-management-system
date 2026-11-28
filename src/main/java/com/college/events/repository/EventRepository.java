package com.college.events.repository;

import com.college.events.model.Event;
import com.college.events.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface EventRepository extends JpaRepository<Event, Long> {
    Optional<Event> findByTitle(String title);
    List<Event> findByStatus(Event.EventStatus status);
    List<Event> findByCategoryId(Long categoryId);
    List<Event> findByOrganizer(User organizer);
    List<Event> findByOrganizerOrderByEventDateDesc(User organizer);
    List<Event> findAllByOrderByEventDateDesc();
    long countByCategoryId(Long categoryId);
    long countByStatus(Event.EventStatus status);
    List<Event> findByStatusAndEventDateBefore(Event.EventStatus status, LocalDate date);

    @Query("SELECT e FROM Event e WHERE e.status = 'UPCOMING' ORDER BY e.eventDate ASC")
    List<Event> findUpcomingEvents();

    /** Upcoming events approved by an admin: the ones students can see and join. */
    @Query("SELECT e FROM Event e, EventApproval a WHERE a.event = e AND a.status = 'APPROVED' " +
           "AND e.status = 'UPCOMING' ORDER BY e.eventDate ASC")
    List<Event> findApprovedUpcomingEvents();

    @Query("SELECT e FROM Event e, EventApproval a WHERE a.event = e AND a.status = 'APPROVED' " +
           "AND e.category.id = :categoryId ORDER BY e.eventDate ASC")
    List<Event> findApprovedByCategoryId(@Param("categoryId") Long categoryId);

    @Query("SELECT e FROM Event e, EventApproval a WHERE a.event = e AND a.status = 'APPROVED' " +
           "ORDER BY e.eventDate DESC")
    List<Event> findAllApproved();

    @Query("SELECT COUNT(r) FROM EventRegistration r WHERE r.event.id = :eventId AND r.status = 'REGISTERED'")
    long countRegisteredParticipants(@Param("eventId") Long eventId);
}
