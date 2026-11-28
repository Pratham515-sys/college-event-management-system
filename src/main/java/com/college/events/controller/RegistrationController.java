package com.college.events.controller;

import com.college.events.dto.Dtos.RegistrationResponse;
import com.college.events.model.User;
import com.college.events.service.EventRegistrationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/registrations")
@RequiredArgsConstructor
public class RegistrationController {

    private final EventRegistrationService registrationService;

    @PostMapping("/events/{eventId}")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<RegistrationResponse> register(@PathVariable Long eventId,
                                                          @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(registrationService.register(eventId, user));
    }

    @DeleteMapping("/{registrationId}")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<Void> cancel(@PathVariable Long registrationId,
                                        @AuthenticationPrincipal User user) {
        registrationService.cancel(registrationId, user);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<List<RegistrationResponse>> getMyRegistrations(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(registrationService.getMyRegistrations(user.getId()));
    }

    @GetMapping("/events/{eventId}")
    @PreAuthorize("hasAnyRole('COORDINATOR', 'ADMIN')")
    public ResponseEntity<List<RegistrationResponse>> getEventRegistrations(@PathVariable Long eventId,
                                                                            @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(registrationService.getEventRegistrations(eventId, user));
    }
}
