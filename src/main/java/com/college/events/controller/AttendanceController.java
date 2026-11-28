package com.college.events.controller;

import com.college.events.dto.Dtos.*;
import com.college.events.model.User;
import com.college.events.service.AttendanceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/attendance")
@RequiredArgsConstructor
public class AttendanceController {

    private final AttendanceService attendanceService;

    @PostMapping
    @PreAuthorize("hasAnyRole('COORDINATOR', 'ADMIN')")
    public ResponseEntity<AttendanceResponse> mark(@Valid @RequestBody AttendanceRequest request,
                                                    @AuthenticationPrincipal User coordinator) {
        return ResponseEntity.ok(attendanceService.markAttendance(request, coordinator));
    }

    @GetMapping("/events/{eventId}")
    @PreAuthorize("hasAnyRole('COORDINATOR', 'ADMIN')")
    public ResponseEntity<List<AttendanceResponse>> getEventAttendance(@PathVariable Long eventId,
                                                                       @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(attendanceService.getEventAttendance(eventId, user));
    }

    @GetMapping("/registrations/{registrationId}")
    public ResponseEntity<AttendanceResponse> getByRegistration(@PathVariable Long registrationId,
                                                                @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(attendanceService.getByRegistration(registrationId, user));
    }
}
