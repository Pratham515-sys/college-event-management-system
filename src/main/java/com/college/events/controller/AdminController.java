package com.college.events.controller;

import com.college.events.dto.Dtos.StatsResponse;
import com.college.events.dto.Dtos.UserResponse;
import com.college.events.model.EventApproval;
import com.college.events.model.Event;
import com.college.events.model.User;
import com.college.events.repository.*;
import com.college.events.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminController {

    private final UserRepository userRepository;
    private final EventRepository eventRepository;
    private final EventApprovalRepository approvalRepository;
    private final EventRegistrationRepository registrationRepository;
    private final CertificateRepository certificateRepository;
    private final FeedbackRepository feedbackRepository;
    private final AuthService authService;

    /** Dashboard numbers for the admin panel. */
    @GetMapping("/stats")
    public ResponseEntity<StatsResponse> stats() {
        return ResponseEntity.ok(new StatsResponse(
                userRepository.count(),
                userRepository.countByRole(User.Role.STUDENT),
                userRepository.countByRole(User.Role.COORDINATOR),
                eventRepository.count(),
                eventRepository.countByStatus(Event.EventStatus.UPCOMING),
                approvalRepository.countByStatus(EventApproval.ApprovalStatus.PENDING),
                registrationRepository.count(),
                certificateRepository.count(),
                feedbackRepository.count()));
    }

    @GetMapping("/users")
    public ResponseEntity<List<UserResponse>> users() {
        return ResponseEntity.ok(userRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(authService::toUserResponse).toList());
    }
}
