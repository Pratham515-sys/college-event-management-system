package com.college.events.controller;

import com.college.events.dto.Dtos.ApprovalRequest;
import com.college.events.dto.Dtos.ApprovalResponse;
import com.college.events.model.User;
import com.college.events.service.EventApprovalService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/approvals")
@RequiredArgsConstructor
public class EventApprovalController {

    private final EventApprovalService approvalService;

    @GetMapping("/pending")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<ApprovalResponse>> getPending() {
        return ResponseEntity.ok(approvalService.getPending());
    }

    /** Full approval history (pending, approved and rejected). */
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<ApprovalResponse>> getAll() {
        return ResponseEntity.ok(approvalService.getAll());
    }

    @PutMapping("/{approvalId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApprovalResponse> review(@PathVariable Long approvalId,
                                                   @Valid @RequestBody ApprovalRequest request,
                                                   @AuthenticationPrincipal User admin) {
        return ResponseEntity.ok(approvalService.review(approvalId, request, admin));
    }

    @GetMapping("/events/{eventId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'COORDINATOR')")
    public ResponseEntity<ApprovalResponse> getByEvent(@PathVariable Long eventId,
                                                       @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(approvalService.getByEvent(eventId, user));
    }
}
