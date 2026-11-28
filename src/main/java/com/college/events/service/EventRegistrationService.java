package com.college.events.service;

import com.college.events.dto.Dtos.RegistrationResponse;
import com.college.events.exception.BusinessException;
import com.college.events.exception.ResourceNotFoundException;
import com.college.events.model.*;
import com.college.events.repository.EventRegistrationRepository;
import com.college.events.repository.FeedbackRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class EventRegistrationService {

    private final EventRegistrationRepository registrationRepository;
    private final EventService eventService;
    private final NotificationService notificationService;
    private final FeedbackRepository feedbackRepository;

    public EventRegistrationService(EventRegistrationRepository registrationRepository,
                                    EventService eventService, NotificationService notificationService,
                                    FeedbackRepository feedbackRepository) {
        this.registrationRepository = registrationRepository;
        this.eventService = eventService;
        this.notificationService = notificationService;
        this.feedbackRepository = feedbackRepository;
    }

    @Transactional
    public RegistrationResponse register(Long eventId, User student) {
        Event event = eventService.findById(eventId);

        if (!eventService.isApproved(event))
            throw new BusinessException("This event has not been approved yet");

        if (event.getStatus() != Event.EventStatus.UPCOMING)
            throw new BusinessException("Event is not open for registration");

        if (event.getRegistrationDeadline() != null && LocalDate.now().isAfter(event.getRegistrationDeadline()))
            throw new BusinessException("Registration deadline has passed");

        EventRegistration existing = registrationRepository.findByStudentIdAndEventId(student.getId(), eventId).orElse(null);
        if (existing != null && existing.getStatus() != EventRegistration.RegistrationStatus.CANCELLED)
            throw new BusinessException("Already registered for this event");

        long registered = registrationRepository.countByEventIdAndStatus(
                eventId, EventRegistration.RegistrationStatus.REGISTERED);

        EventRegistration.RegistrationStatus status = registered >= event.getMaxCapacity()
                ? EventRegistration.RegistrationStatus.WAITLISTED
                : EventRegistration.RegistrationStatus.REGISTERED;

        EventRegistration registration;
        if (existing != null) {
            // Re-registering after a cancellation reuses the row (one row per student+event)
            existing.setStatus(status);
            registration = registrationRepository.save(existing);
        } else {
            registration = registrationRepository.save(EventRegistration.builder()
                    .student(student)
                    .event(event)
                    .status(status)
                    .build());
        }

        if (status == EventRegistration.RegistrationStatus.REGISTERED) {
            notificationService.send(student,
                    "Registration confirmed: " + event.getTitle(),
                    "You are registered for \"" + event.getTitle() + "\" on " + event.getEventDate() + " at "
                            + event.getStartTime() + ", " + event.getVenue() + ".",
                    Notification.NotificationType.REGISTRATION_SUCCESS);
        } else {
            notificationService.send(student,
                    "Waitlisted: " + event.getTitle(),
                    "\"" + event.getTitle() + "\" is full, so you have been added to the waitlist. "
                            + "You will be notified automatically if a seat opens up.",
                    Notification.NotificationType.REGISTRATION_SUCCESS);
        }

        return toResponse(registration);
    }

    @Transactional
    public void cancel(Long registrationId, User student) {
        EventRegistration registration = findById(registrationId);
        if (!registration.getStudent().getId().equals(student.getId()))
            throw new BusinessException("Not your registration");
        if (registration.getStatus() == EventRegistration.RegistrationStatus.CANCELLED)
            throw new BusinessException("Registration already cancelled");
        if (registration.getEvent().getStatus() != Event.EventStatus.UPCOMING)
            throw new BusinessException("You can only cancel registrations for upcoming events");

        boolean freedASeat = registration.getStatus() == EventRegistration.RegistrationStatus.REGISTERED;
        registration.setStatus(EventRegistration.RegistrationStatus.CANCELLED);
        registrationRepository.save(registration);

        // Only a cancelled REGISTERED seat frees capacity; leaving the waitlist does not
        if (freedASeat) eventService.promoteFromWaitlist(registration.getEvent());
    }

    public List<RegistrationResponse> getMyRegistrations(Long studentId) {
        return registrationRepository.findByStudentIdOrderByRegistrationDateDesc(studentId)
                .stream().map(this::toResponse).toList();
    }

    public List<RegistrationResponse> getEventRegistrations(Long eventId, User user) {
        Event event = eventService.findById(eventId);
        if (!eventService.canManage(event, user))
            throw new BusinessException("Only the event organizer or an admin can view registrations");
        return registrationRepository.findByEventIdOrderByRegistrationDateAsc(eventId)
                .stream().map(this::toResponse).toList();
    }

    public EventRegistration findById(Long id) {
        return registrationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Registration not found: " + id));
    }

    public RegistrationResponse toResponse(EventRegistration r) {
        RegistrationResponse res = new RegistrationResponse();
        res.setId(r.getId());
        res.setEventId(r.getEvent().getId());
        res.setEventTitle(r.getEvent().getTitle());
        res.setEventDate(r.getEvent().getEventDate());
        res.setEventStatus(r.getEvent().getStatus().name());
        res.setVenue(r.getEvent().getVenue());
        res.setRegistrationDate(r.getRegistrationDate());
        res.setStatus(r.getStatus().name());
        res.setStudentName(r.getStudent().getName());
        res.setStudentEmail(r.getStudent().getEmail());
        res.setStudentDepartment(r.getStudent().getDepartment());
        if (r.getAttendance() != null) res.setAttendanceStatus(r.getAttendance().getStatus().name());
        if (r.getCertificate() != null) res.setCertificateNumber(r.getCertificate().getCertificateNumber());
        res.setFeedbackSubmitted(feedbackRepository.existsByStudentIdAndEventId(
                r.getStudent().getId(), r.getEvent().getId()));
        return res;
    }
}
