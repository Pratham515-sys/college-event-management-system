package com.college.events.service;

import com.college.events.dto.Dtos.*;
import com.college.events.exception.BusinessException;
import com.college.events.exception.ResourceNotFoundException;
import com.college.events.model.*;
import com.college.events.repository.AttendanceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class AttendanceService {

    private final AttendanceRepository attendanceRepository;
    private final EventRegistrationService registrationService;
    private final EventService eventService;

    public AttendanceService(AttendanceRepository attendanceRepository,
                             EventRegistrationService registrationService,
                             EventService eventService) {
        this.attendanceRepository = attendanceRepository;
        this.registrationService = registrationService;
        this.eventService = eventService;
    }

    @Transactional
    public AttendanceResponse markAttendance(AttendanceRequest request, User coordinator) {
        EventRegistration registration = registrationService.findById(request.getRegistrationId());
        Event event = registration.getEvent();

        if (!eventService.canManage(event, coordinator))
            throw new BusinessException("Only the event organizer or an admin can mark attendance");

        if (event.getStatus() == Event.EventStatus.CANCELLED)
            throw new BusinessException("Event has been cancelled");

        if (event.getEventDate().isAfter(LocalDate.now()))
            throw new BusinessException("Attendance can only be marked on or after the event date (" + event.getEventDate() + ")");

        if (registration.getStatus() != EventRegistration.RegistrationStatus.REGISTERED)
            throw new BusinessException("Student is not registered for this event (status: " + registration.getStatus() + ")");

        Attendance attendance = attendanceRepository.findByEventRegistrationId(request.getRegistrationId())
                .orElse(Attendance.builder().eventRegistration(registration).build());

        attendance.setStatus(request.getStatus());
        attendance.setMarkedAt(LocalDateTime.now());
        attendance.setMarkedBy(coordinator);
        attendance.setCheckInMethod(request.getCheckInMethod());

        Attendance saved = attendanceRepository.save(attendance);
        registration.setAttendance(saved); // keep both sides of the relation in sync
        return toResponse(saved);
    }

    public List<AttendanceResponse> getEventAttendance(Long eventId, User user) {
        Event event = eventService.findById(eventId);
        if (!eventService.canManage(event, user))
            throw new BusinessException("Only the event organizer or an admin can view attendance");
        return attendanceRepository.findByEventRegistrationEventId(eventId)
                .stream().map(this::toResponse).toList();
    }

    public AttendanceResponse getByRegistration(Long registrationId, User user) {
        EventRegistration registration = registrationService.findById(registrationId);
        boolean isOwner = registration.getStudent().getId().equals(user.getId());
        if (!isOwner && !eventService.canManage(registration.getEvent(), user))
            throw new BusinessException("You cannot view this attendance record");
        return attendanceRepository.findByEventRegistrationId(registrationId)
                .map(this::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Attendance record not found"));
    }

    private AttendanceResponse toResponse(Attendance a) {
        AttendanceResponse r = new AttendanceResponse();
        r.setId(a.getId());
        r.setStudentName(a.getEventRegistration().getStudent().getName());
        r.setEventTitle(a.getEventRegistration().getEvent().getTitle());
        r.setStatus(a.getStatus());
        r.setMarkedAt(a.getMarkedAt());
        r.setCheckInMethod(a.getCheckInMethod());
        return r;
    }
}
