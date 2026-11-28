package com.college.events.service;

import com.college.events.dto.Dtos.ApprovalRequest;
import com.college.events.dto.Dtos.ApprovalResponse;
import com.college.events.exception.BusinessException;
import com.college.events.exception.ResourceNotFoundException;
import com.college.events.model.*;
import com.college.events.repository.EventApprovalRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class EventApprovalService {

    private final EventApprovalRepository approvalRepository;
    private final EventService eventService;
    private final NotificationService notificationService;

    @Transactional
    public ApprovalResponse review(Long approvalId, ApprovalRequest request, User admin) {
        EventApproval approval = approvalRepository.findById(approvalId)
                .orElseThrow(() -> new ResourceNotFoundException("Approval request not found"));

        if (approval.getStatus() != EventApproval.ApprovalStatus.PENDING)
            throw new BusinessException("Approval already processed");

        if (request.getStatus() == EventApproval.ApprovalStatus.PENDING)
            throw new BusinessException("Status must be APPROVED or REJECTED");

        Event event = approval.getEvent();
        if (event.getStatus() == Event.EventStatus.CANCELLED)
            throw new BusinessException("This event was already cancelled by its organizer");

        approval.setStatus(request.getStatus());
        approval.setReviewComments(request.getReviewComments());
        approval.setReviewedBy(admin);
        approval.setReviewedAt(LocalDateTime.now());

        if (request.getStatus() == EventApproval.ApprovalStatus.REJECTED) {
            event.setStatus(Event.EventStatus.CANCELLED);
        }

        String comments = request.getReviewComments() != null && !request.getReviewComments().isBlank()
                ? " Comments: " + request.getReviewComments() : "";
        String outcome = request.getStatus() == EventApproval.ApprovalStatus.APPROVED
                ? "approved and is now visible to students." : "rejected.";
        notificationService.send(event.getOrganizer(),
                "Event " + request.getStatus().name().toLowerCase() + ": " + event.getTitle(),
                "Your event \"" + event.getTitle() + "\" has been " + outcome + comments,
                Notification.NotificationType.SCHEDULE_CHANGED);

        return toResponse(approvalRepository.save(approval));
    }

    public List<ApprovalResponse> getPending() {
        return approvalRepository.findByStatusOrderBySubmittedAtAsc(EventApproval.ApprovalStatus.PENDING)
                .stream().map(this::toResponse).toList();
    }

    public List<ApprovalResponse> getAll() {
        return approvalRepository.findAllByOrderBySubmittedAtDesc().stream().map(this::toResponse).toList();
    }

    public ApprovalResponse getByEvent(Long eventId, User user) {
        Event event = eventService.findById(eventId);
        if (!eventService.canManage(event, user))
            throw new BusinessException("Only the event organizer or an admin can view this approval");
        return approvalRepository.findByEventId(eventId)
                .map(this::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("No approval found for event: " + eventId));
    }

    private ApprovalResponse toResponse(EventApproval a) {
        Event e = a.getEvent();
        return new ApprovalResponse(a.getId(), e.getId(), e.getTitle(), e.getEventDate(), e.getVenue(),
                e.getCategory().getName(), e.getOrganizer().getName(), a.getStatus(), a.getReviewComments(),
                a.getReviewedBy() != null ? a.getReviewedBy().getName() : null,
                a.getSubmittedAt(), a.getReviewedAt());
    }
}
