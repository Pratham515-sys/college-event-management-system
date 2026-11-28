package com.college.events.service;

import com.college.events.dto.Dtos.*;
import com.college.events.exception.BusinessException;
import com.college.events.model.*;
import com.college.events.repository.AttendanceRepository;
import com.college.events.repository.EventRegistrationRepository;
import com.college.events.repository.FeedbackRepository;
import com.college.events.service.EventService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class FeedbackService {

    private final FeedbackRepository feedbackRepository;
    private final EventRegistrationRepository registrationRepository;
    private final AttendanceRepository attendanceRepository;
    private final EventService eventService;

    public FeedbackResponse submit(FeedbackRequest request, User student) {
        if (eventService.findById(request.getEventId()).getStatus() == Event.EventStatus.CANCELLED)
            throw new BusinessException("Cannot give feedback for a cancelled event");

        if (feedbackRepository.existsByStudentIdAndEventId(student.getId(), request.getEventId()))
            throw new BusinessException("Feedback already submitted for this event");

        EventRegistration registration = registrationRepository
                .findByStudentIdAndEventId(student.getId(), request.getEventId())
                .orElseThrow(() -> new BusinessException("You are not registered for this event"));

        Attendance attendance = attendanceRepository.findByEventRegistrationId(registration.getId())
                .orElseThrow(() -> new BusinessException("No attendance record found"));

        if (attendance.getStatus() != Attendance.AttendanceStatus.PRESENT)
            throw new BusinessException("Only attendees can submit feedback");

        Feedback feedback = feedbackRepository.save(Feedback.builder()
                .student(student)
                .event(eventService.findById(request.getEventId()))
                .rating(request.getRating())
                .comments(request.getComments())
                .build());

        return toResponse(feedback);
    }

    public List<FeedbackResponse> getEventFeedback(Long eventId) {
        return feedbackRepository.findByEventId(eventId).stream()
                .sorted((a, b) -> b.getSubmittedAt().compareTo(a.getSubmittedAt()))
                .map(this::toResponse).toList();
    }

    public Double getAverageRating(Long eventId) {
        return feedbackRepository.findAverageRatingByEventId(eventId);
    }

    private FeedbackResponse toResponse(Feedback f) {
        FeedbackResponse r = new FeedbackResponse();
        r.setId(f.getId());
        r.setStudentName(f.getStudent().getName());
        r.setRating(f.getRating());
        r.setComments(f.getComments());
        r.setSubmittedAt(f.getSubmittedAt());
        return r;
    }
}
