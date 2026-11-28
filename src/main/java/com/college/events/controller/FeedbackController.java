package com.college.events.controller;

import com.college.events.dto.Dtos.*;
import com.college.events.model.User;
import com.college.events.service.FeedbackService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/feedback")
@RequiredArgsConstructor
public class FeedbackController {

    private final FeedbackService feedbackService;

    @PostMapping
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<FeedbackResponse> submit(@Valid @RequestBody FeedbackRequest request,
                                                    @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(feedbackService.submit(request, user));
    }

    @GetMapping("/events/{eventId}")
    public ResponseEntity<List<FeedbackResponse>> getEventFeedback(@PathVariable Long eventId) {
        return ResponseEntity.ok(feedbackService.getEventFeedback(eventId));
    }

    @GetMapping("/events/{eventId}/rating")
    public ResponseEntity<Map<String, Double>> getAverageRating(@PathVariable Long eventId) {
        Double avg = feedbackService.getAverageRating(eventId);
        return ResponseEntity.ok(Map.of("averageRating", avg != null ? Math.round(avg * 10) / 10.0 : 0.0));
    }
}
