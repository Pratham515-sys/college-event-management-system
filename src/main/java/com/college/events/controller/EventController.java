package com.college.events.controller;

import com.college.events.dto.Dtos.*;
import com.college.events.model.User;
import com.college.events.service.EventService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/events")
@RequiredArgsConstructor
public class EventController {

    private final EventService eventService;

    /** Approved events for everyone; admins get every event. */
    @GetMapping
    public ResponseEntity<List<EventResponse>> getAll(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(eventService.getAll(user));
    }

    /** Approved, upcoming events (public listing). */
    @GetMapping("/upcoming")
    public ResponseEntity<List<EventResponse>> getUpcoming() {
        return ResponseEntity.ok(eventService.getUpcoming());
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('COORDINATOR')")
    public ResponseEntity<List<EventResponse>> getMyEvents(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(eventService.getMyEvents(user));
    }

    @GetMapping("/{id}")
    public ResponseEntity<EventResponse> getById(@PathVariable Long id, @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(eventService.getById(id, user));
    }

    @GetMapping("/category/{categoryId}")
    public ResponseEntity<List<EventResponse>> getByCategory(@PathVariable Long categoryId) {
        return ResponseEntity.ok(eventService.getByCategory(categoryId));
    }

    @PostMapping
    @PreAuthorize("hasRole('COORDINATOR')")
    public ResponseEntity<EventResponse> create(@Valid @RequestBody EventRequest request,
                                                @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(eventService.create(request, user));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('COORDINATOR')")
    public ResponseEntity<EventResponse> update(@PathVariable Long id,
                                                @Valid @RequestBody EventRequest request,
                                                @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(eventService.update(id, request, user));
    }

    /** Cancels the event (soft delete) and notifies registered students. */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('COORDINATOR', 'ADMIN')")
    public ResponseEntity<Void> cancel(@PathVariable Long id, @AuthenticationPrincipal User user) {
        eventService.cancel(id, user);
        return ResponseEntity.noContent().build();
    }
}
