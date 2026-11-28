package com.college.events.service;

import com.college.events.dto.Dtos.*;
import com.college.events.exception.BusinessException;
import com.college.events.exception.ResourceNotFoundException;
import com.college.events.model.*;
import com.college.events.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class EventService {

    private static final Logger log = LoggerFactory.getLogger(EventService.class);

    private final EventRepository eventRepository;
    private final CategoryRepository categoryRepository;
    private final EventApprovalRepository approvalRepository;
    private final NotificationService notificationService;
    private final EventRegistrationRepository registrationRepository;
    private final EventImageRepository imageRepository;
    private final UserRepository userRepository;

    public EventService(EventRepository eventRepository, CategoryRepository categoryRepository,
                        EventApprovalRepository approvalRepository, NotificationService notificationService,
                        EventRegistrationRepository registrationRepository, EventImageRepository imageRepository,
                        UserRepository userRepository) {
        this.eventRepository = eventRepository; this.categoryRepository = categoryRepository;
        this.approvalRepository = approvalRepository; this.notificationService = notificationService;
        this.registrationRepository = registrationRepository; this.imageRepository = imageRepository;
        this.userRepository = userRepository;
    }

    // ─── Create / update / cancel ────────────────────────────────────────────

    @Transactional
    public EventResponse create(EventRequest request, User organizer) {
        validateDates(request);
        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));

        Event event = eventRepository.save(Event.builder()
                .title(request.getTitle().trim())
                .description(request.getDescription())
                .eventDate(request.getEventDate())
                .startTime(request.getStartTime())
                .endTime(request.getEndTime())
                .venue(request.getVenue().trim())
                .maxCapacity(request.getMaxCapacity())
                .registrationDeadline(request.getRegistrationDeadline())
                .status(Event.EventStatus.UPCOMING)
                .category(category)
                .organizer(organizer)
                .build());

        // Every new event needs admin approval before students can see or join it
        approvalRepository.save(EventApproval.builder()
                .event(event)
                .status(EventApproval.ApprovalStatus.PENDING)
                .build());

        userRepository.findAll().stream()
                .filter(u -> u.getRole() == User.Role.ADMIN)
                .forEach(admin -> notificationService.send(admin,
                        "New event awaiting approval: " + event.getTitle(),
                        organizer.getName() + " submitted \"" + event.getTitle() + "\" on " + event.getEventDate()
                                + " at " + event.getVenue() + ". Please review it in the admin panel.",
                        Notification.NotificationType.SCHEDULE_CHANGED));

        return toResponse(event);
    }

    @Transactional
    public EventResponse update(Long id, EventRequest request, User organizer) {
        Event event = findById(id);
        if (!event.getOrganizer().getId().equals(organizer.getId()))
            throw new BusinessException("You are not the organizer of this event");
        if (event.getStatus() == Event.EventStatus.CANCELLED || event.getStatus() == Event.EventStatus.COMPLETED)
            throw new BusinessException("A " + event.getStatus().name().toLowerCase() + " event cannot be edited");
        validateDates(request);

        long registered = registrationRepository.countByEventIdAndStatus(id, EventRegistration.RegistrationStatus.REGISTERED);
        if (request.getMaxCapacity() < registered)
            throw new BusinessException("Capacity cannot be lower than the " + registered + " students already registered");

        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));

        boolean scheduleChanged = !event.getEventDate().equals(request.getEventDate())
                || !event.getStartTime().equals(request.getStartTime())
                || !event.getEndTime().equals(request.getEndTime())
                || !event.getVenue().equals(request.getVenue().trim());

        event.setTitle(request.getTitle().trim());
        event.setDescription(request.getDescription());
        event.setEventDate(request.getEventDate());
        event.setStartTime(request.getStartTime());
        event.setEndTime(request.getEndTime());
        event.setVenue(request.getVenue().trim());
        event.setMaxCapacity(request.getMaxCapacity());
        event.setRegistrationDeadline(request.getRegistrationDeadline());
        event.setCategory(category);
        Event saved = eventRepository.save(event);

        if (scheduleChanged) {
            registrationRepository.findByEventId(id).stream()
                    .filter(r -> r.getStatus() != EventRegistration.RegistrationStatus.CANCELLED)
                    .forEach(r -> notificationService.send(r.getStudent(),
                            "Schedule changed: " + saved.getTitle(),
                            "New schedule: " + saved.getEventDate() + ", " + saved.getStartTime() + " - "
                                    + saved.getEndTime() + " at " + saved.getVenue() + ".",
                            Notification.NotificationType.SCHEDULE_CHANGED));
        }

        // If capacity was increased, move waitlisted students into the free spots
        promoteFromWaitlist(saved);
        return toResponse(saved);
    }

    @Transactional
    public void cancel(Long id, User user) {
        Event event = findById(id);
        boolean isAdmin = user.getRole() == User.Role.ADMIN;
        if (!isAdmin && !event.getOrganizer().getId().equals(user.getId()))
            throw new BusinessException("You are not the organizer of this event");
        if (event.getStatus() == Event.EventStatus.CANCELLED)
            throw new BusinessException("Event is already cancelled");
        if (event.getStatus() == Event.EventStatus.COMPLETED)
            throw new BusinessException("A completed event cannot be cancelled");

        event.setStatus(Event.EventStatus.CANCELLED);
        eventRepository.save(event);

        registrationRepository.findByEventId(id).stream()
                .filter(r -> r.getStatus() != EventRegistration.RegistrationStatus.CANCELLED)
                .forEach(r -> notificationService.send(r.getStudent(),
                        "Event cancelled: " + event.getTitle(),
                        "We regret to inform you that \"" + event.getTitle() + "\" scheduled for "
                                + event.getEventDate() + " has been cancelled.",
                        Notification.NotificationType.EVENT_CANCELLED));
    }

    /**
     * Fills free seats with waitlisted students in the order they registered.
     * Called after a cancellation or a capacity increase.
     */
    @Transactional
    public void promoteFromWaitlist(Event event) {
        long registered = registrationRepository.countByEventIdAndStatus(
                event.getId(), EventRegistration.RegistrationStatus.REGISTERED);
        long freeSeats = event.getMaxCapacity() - registered;
        if (freeSeats <= 0) return;

        registrationRepository.findByEventIdAndStatusOrderByRegistrationDateAscIdAsc(
                        event.getId(), EventRegistration.RegistrationStatus.WAITLISTED)
                .stream().limit(freeSeats)
                .forEach(w -> {
                    w.setStatus(EventRegistration.RegistrationStatus.REGISTERED);
                    registrationRepository.save(w);
                    notificationService.send(w.getStudent(),
                            "Spot available: " + event.getTitle(),
                            "Good news! A seat opened up and you have been moved from the waitlist to REGISTERED for \""
                                    + event.getTitle() + "\" on " + event.getEventDate() + ".",
                            Notification.NotificationType.REGISTRATION_SUCCESS);
                });
    }

    // ─── Automatic status updates ────────────────────────────────────────────

    /** Marks events whose date has passed as COMPLETED. Runs at startup and every night at 00:05. */
    @EventListener(ApplicationReadyEvent.class)
    @Scheduled(cron = "0 5 0 * * *")
    @Transactional
    public void completePastEvents() {
        List<Event> past = eventRepository.findByStatusAndEventDateBefore(Event.EventStatus.UPCOMING, LocalDate.now());
        past.forEach(e -> e.setStatus(Event.EventStatus.COMPLETED));
        eventRepository.saveAll(past);
        if (!past.isEmpty()) log.info("Marked {} past event(s) as COMPLETED", past.size());
    }

    // ─── Queries ─────────────────────────────────────────────────────────────

    /** Admins see every event; everyone else only sees approved events. */
    public List<EventResponse> getAll(User viewer) {
        List<Event> events = isAdmin(viewer)
                ? eventRepository.findAllByOrderByEventDateDesc()
                : eventRepository.findAllApproved();
        return events.stream().map(this::toResponse).toList();
    }

    public List<EventResponse> getUpcoming() {
        return eventRepository.findApprovedUpcomingEvents().stream().map(this::toResponse).toList();
    }

    public EventResponse getById(Long id, User viewer) {
        Event event = findById(id);
        if (!isVisibleTo(event, viewer))
            throw new ResourceNotFoundException("Event not found: " + id);
        return toResponse(event);
    }

    public List<EventResponse> getByCategory(Long categoryId) {
        return eventRepository.findApprovedByCategoryId(categoryId).stream().map(this::toResponse).toList();
    }

    public List<EventResponse> getMyEvents(User organizer) {
        return eventRepository.findByOrganizerOrderByEventDateDesc(organizer).stream().map(this::toResponse).toList();
    }

    public Event findById(Long id) {
        return eventRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found: " + id));
    }

    public boolean isApproved(Event event) {
        return approvalRepository.findByEventId(event.getId())
                .map(a -> a.getStatus() == EventApproval.ApprovalStatus.APPROVED)
                .orElse(false);
    }

    /** True if the user is the event's organizer or an admin. */
    public boolean canManage(Event event, User user) {
        return user != null && (isAdmin(user) || event.getOrganizer().getId().equals(user.getId()));
    }

    private boolean isVisibleTo(Event event, User viewer) {
        return isApproved(event) || canManage(event, viewer);
    }

    private boolean isAdmin(User user) {
        return user != null && user.getRole() == User.Role.ADMIN;
    }

    private void validateDates(EventRequest request) {
        if (request.getEventDate().isBefore(LocalDate.now()))
            throw new BusinessException("Event date cannot be in the past");
        if (!request.getEndTime().isAfter(request.getStartTime()))
            throw new BusinessException("End time must be after start time");
        if (request.getRegistrationDeadline() != null && request.getRegistrationDeadline().isAfter(request.getEventDate()))
            throw new BusinessException("Registration deadline must be on or before the event date");
    }

    public EventResponse toResponse(Event e) {
        EventResponse r = new EventResponse();
        r.setId(e.getId());
        r.setTitle(e.getTitle());
        r.setDescription(e.getDescription());
        r.setEventDate(e.getEventDate());
        r.setStartTime(e.getStartTime());
        r.setEndTime(e.getEndTime());
        r.setVenue(e.getVenue());
        r.setMaxCapacity(e.getMaxCapacity());
        r.setRegisteredCount(eventRepository.countRegisteredParticipants(e.getId()));
        r.setRegistrationDeadline(e.getRegistrationDeadline());
        r.setStatus(e.getStatus());
        r.setCategory(e.getCategory().getName());
        r.setCategoryId(e.getCategory().getId());
        r.setOrganizer(e.getOrganizer().getName());
        r.setOrganizerId(e.getOrganizer().getId());
        r.setCreatedAt(e.getCreatedAt());
        approvalRepository.findByEventId(e.getId()).ifPresent(a -> {
            r.setApprovalStatus(a.getStatus().name());
            r.setReviewComments(a.getReviewComments());
        });
        imageRepository.findFirstByEventIdOrderByUploadedAtAsc(e.getId())
                .ifPresent(img -> r.setCoverImageUrl("/" + img.getImageUrl()));
        return r;
    }
}
