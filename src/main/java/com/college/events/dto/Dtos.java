package com.college.events.dto;

import com.college.events.model.Attendance;
import com.college.events.model.Event;
import com.college.events.model.EventApproval;
import com.college.events.model.User;
import jakarta.validation.constraints.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public class Dtos {

    // ─── Auth ────────────────────────────────────────────────────────────────

    public static class RegisterRequest {
        @NotBlank String name;
        @Email @NotBlank String email;
        @NotBlank @Size(min = 6) String password;
        @Pattern(regexp = "^[0-9]{10}$") String phone;
        String department;
        User.Role role;

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
        public String getPhone() { return phone; }
        public void setPhone(String phone) { this.phone = phone; }
        public String getDepartment() { return department; }
        public void setDepartment(String department) { this.department = department; }
        public User.Role getRole() { return role; }
        public void setRole(User.Role role) { this.role = role; }
    }

    public static class LoginRequest {
        @Email @NotBlank String email;
        @NotBlank String password;

        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
    }

    public static class AuthResponse {
        String token;
        String email;
        String name;
        User.Role role;

        public AuthResponse(String token, String email, String name, User.Role role) {
            this.token = token; this.email = email; this.name = name; this.role = role;
        }

        public String getToken() { return token; }
        public String getEmail() { return email; }
        public String getName() { return name; }
        public User.Role getRole() { return role; }
    }

    // ─── Event ───────────────────────────────────────────────────────────────

    public static class EventRequest {
        @NotBlank String title;
        String description;
        @NotNull LocalDate eventDate;
        @NotNull LocalTime startTime;
        @NotNull LocalTime endTime;
        @NotBlank String venue;
        @Min(1) int maxCapacity;
        LocalDate registrationDeadline;
        @NotNull Long categoryId;

        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public LocalDate getEventDate() { return eventDate; }
        public void setEventDate(LocalDate eventDate) { this.eventDate = eventDate; }
        public LocalTime getStartTime() { return startTime; }
        public void setStartTime(LocalTime startTime) { this.startTime = startTime; }
        public LocalTime getEndTime() { return endTime; }
        public void setEndTime(LocalTime endTime) { this.endTime = endTime; }
        public String getVenue() { return venue; }
        public void setVenue(String venue) { this.venue = venue; }
        public int getMaxCapacity() { return maxCapacity; }
        public void setMaxCapacity(int maxCapacity) { this.maxCapacity = maxCapacity; }
        public LocalDate getRegistrationDeadline() { return registrationDeadline; }
        public void setRegistrationDeadline(LocalDate registrationDeadline) { this.registrationDeadline = registrationDeadline; }
        public Long getCategoryId() { return categoryId; }
        public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }
    }

    public static class EventResponse {
        Long id;
        String title;
        String description;
        LocalDate eventDate;
        LocalTime startTime;
        LocalTime endTime;
        String venue;
        int maxCapacity;
        long registeredCount;
        LocalDate registrationDeadline;
        Event.EventStatus status;
        String category;
        Long categoryId;
        String organizer;
        Long organizerId;
        String approvalStatus;
        String reviewComments;
        String coverImageUrl;
        LocalDateTime createdAt;

        public Long getCategoryId() { return categoryId; }
        public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }
        public Long getOrganizerId() { return organizerId; }
        public void setOrganizerId(Long organizerId) { this.organizerId = organizerId; }
        public String getApprovalStatus() { return approvalStatus; }
        public void setApprovalStatus(String approvalStatus) { this.approvalStatus = approvalStatus; }
        public String getReviewComments() { return reviewComments; }
        public void setReviewComments(String reviewComments) { this.reviewComments = reviewComments; }
        public String getCoverImageUrl() { return coverImageUrl; }
        public void setCoverImageUrl(String coverImageUrl) { this.coverImageUrl = coverImageUrl; }
        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public LocalDate getEventDate() { return eventDate; }
        public void setEventDate(LocalDate eventDate) { this.eventDate = eventDate; }
        public LocalTime getStartTime() { return startTime; }
        public void setStartTime(LocalTime startTime) { this.startTime = startTime; }
        public LocalTime getEndTime() { return endTime; }
        public void setEndTime(LocalTime endTime) { this.endTime = endTime; }
        public String getVenue() { return venue; }
        public void setVenue(String venue) { this.venue = venue; }
        public int getMaxCapacity() { return maxCapacity; }
        public void setMaxCapacity(int maxCapacity) { this.maxCapacity = maxCapacity; }
        public long getRegisteredCount() { return registeredCount; }
        public void setRegisteredCount(long registeredCount) { this.registeredCount = registeredCount; }
        public LocalDate getRegistrationDeadline() { return registrationDeadline; }
        public void setRegistrationDeadline(LocalDate registrationDeadline) { this.registrationDeadline = registrationDeadline; }
        public Event.EventStatus getStatus() { return status; }
        public void setStatus(Event.EventStatus status) { this.status = status; }
        public String getCategory() { return category; }
        public void setCategory(String category) { this.category = category; }
        public String getOrganizer() { return organizer; }
        public void setOrganizer(String organizer) { this.organizer = organizer; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    }

    // ─── Registration ────────────────────────────────────────────────────────

    public static class RegistrationResponse {
        Long id;
        String eventTitle;
        LocalDate eventDate;
        String venue;
        LocalDateTime registrationDate;
        String status;
        Long eventId;
        String eventStatus;
        String studentName;
        String studentEmail;
        String studentDepartment;
        String attendanceStatus;
        String certificateNumber;
        boolean feedbackSubmitted;

        public Long getEventId() { return eventId; }
        public void setEventId(Long eventId) { this.eventId = eventId; }
        public String getEventStatus() { return eventStatus; }
        public void setEventStatus(String eventStatus) { this.eventStatus = eventStatus; }
        public String getStudentName() { return studentName; }
        public void setStudentName(String studentName) { this.studentName = studentName; }
        public String getStudentEmail() { return studentEmail; }
        public void setStudentEmail(String studentEmail) { this.studentEmail = studentEmail; }
        public String getStudentDepartment() { return studentDepartment; }
        public void setStudentDepartment(String studentDepartment) { this.studentDepartment = studentDepartment; }
        public String getAttendanceStatus() { return attendanceStatus; }
        public void setAttendanceStatus(String attendanceStatus) { this.attendanceStatus = attendanceStatus; }
        public String getCertificateNumber() { return certificateNumber; }
        public void setCertificateNumber(String certificateNumber) { this.certificateNumber = certificateNumber; }
        public boolean isFeedbackSubmitted() { return feedbackSubmitted; }
        public void setFeedbackSubmitted(boolean feedbackSubmitted) { this.feedbackSubmitted = feedbackSubmitted; }
        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getEventTitle() { return eventTitle; }
        public void setEventTitle(String eventTitle) { this.eventTitle = eventTitle; }
        public LocalDate getEventDate() { return eventDate; }
        public void setEventDate(LocalDate eventDate) { this.eventDate = eventDate; }
        public String getVenue() { return venue; }
        public void setVenue(String venue) { this.venue = venue; }
        public LocalDateTime getRegistrationDate() { return registrationDate; }
        public void setRegistrationDate(LocalDateTime registrationDate) { this.registrationDate = registrationDate; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
    }

    // ─── Attendance ──────────────────────────────────────────────────────────

    public static class AttendanceRequest {
        @NotNull Long registrationId;
        @NotNull Attendance.AttendanceStatus status;
        @NotNull Attendance.CheckInMethod checkInMethod;

        public Long getRegistrationId() { return registrationId; }
        public void setRegistrationId(Long registrationId) { this.registrationId = registrationId; }
        public Attendance.AttendanceStatus getStatus() { return status; }
        public void setStatus(Attendance.AttendanceStatus status) { this.status = status; }
        public Attendance.CheckInMethod getCheckInMethod() { return checkInMethod; }
        public void setCheckInMethod(Attendance.CheckInMethod checkInMethod) { this.checkInMethod = checkInMethod; }
    }

    public static class AttendanceResponse {
        Long id;
        String studentName;
        String eventTitle;
        Attendance.AttendanceStatus status;
        LocalDateTime markedAt;
        Attendance.CheckInMethod checkInMethod;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getStudentName() { return studentName; }
        public void setStudentName(String studentName) { this.studentName = studentName; }
        public String getEventTitle() { return eventTitle; }
        public void setEventTitle(String eventTitle) { this.eventTitle = eventTitle; }
        public Attendance.AttendanceStatus getStatus() { return status; }
        public void setStatus(Attendance.AttendanceStatus status) { this.status = status; }
        public LocalDateTime getMarkedAt() { return markedAt; }
        public void setMarkedAt(LocalDateTime markedAt) { this.markedAt = markedAt; }
        public Attendance.CheckInMethod getCheckInMethod() { return checkInMethod; }
        public void setCheckInMethod(Attendance.CheckInMethod checkInMethod) { this.checkInMethod = checkInMethod; }
    }

    // ─── Feedback ────────────────────────────────────────────────────────────

    public static class FeedbackRequest {
        @NotNull Long eventId;
        @Min(1) @Max(5) int rating;
        String comments;

        public Long getEventId() { return eventId; }
        public void setEventId(Long eventId) { this.eventId = eventId; }
        public int getRating() { return rating; }
        public void setRating(int rating) { this.rating = rating; }
        public String getComments() { return comments; }
        public void setComments(String comments) { this.comments = comments; }
    }

    public static class FeedbackResponse {
        Long id;
        String studentName;
        int rating;
        String comments;
        LocalDateTime submittedAt;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getStudentName() { return studentName; }
        public void setStudentName(String studentName) { this.studentName = studentName; }
        public int getRating() { return rating; }
        public void setRating(int rating) { this.rating = rating; }
        public String getComments() { return comments; }
        public void setComments(String comments) { this.comments = comments; }
        public LocalDateTime getSubmittedAt() { return submittedAt; }
        public void setSubmittedAt(LocalDateTime submittedAt) { this.submittedAt = submittedAt; }
    }

    // ─── Approval ────────────────────────────────────────────────────────────

    public static class ApprovalRequest {
        @NotNull EventApproval.ApprovalStatus status;
        String reviewComments;

        public EventApproval.ApprovalStatus getStatus() { return status; }
        public void setStatus(EventApproval.ApprovalStatus status) { this.status = status; }
        public String getReviewComments() { return reviewComments; }
        public void setReviewComments(String reviewComments) { this.reviewComments = reviewComments; }
    }

    // ─── Certificate ─────────────────────────────────────────────────────────

    public static class CertificateResponse {
        Long id;
        String certificateNumber;
        String eventTitle;
        String studentName;
        LocalDate issueDate;
        String filePath;
        LocalDate eventDate;
        String venue;
        String organizer;

        public LocalDate getEventDate() { return eventDate; }
        public void setEventDate(LocalDate eventDate) { this.eventDate = eventDate; }
        public String getVenue() { return venue; }
        public void setVenue(String venue) { this.venue = venue; }
        public String getOrganizer() { return organizer; }
        public void setOrganizer(String organizer) { this.organizer = organizer; }
        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getCertificateNumber() { return certificateNumber; }
        public void setCertificateNumber(String certificateNumber) { this.certificateNumber = certificateNumber; }
        public String getEventTitle() { return eventTitle; }
        public void setEventTitle(String eventTitle) { this.eventTitle = eventTitle; }
        public String getStudentName() { return studentName; }
        public void setStudentName(String studentName) { this.studentName = studentName; }
        public LocalDate getIssueDate() { return issueDate; }
        public void setIssueDate(LocalDate issueDate) { this.issueDate = issueDate; }
        public String getFilePath() { return filePath; }
        public void setFilePath(String filePath) { this.filePath = filePath; }
    }

    // ─── Notification ────────────────────────────────────────────────────────

    public static class NotificationResponse {
        Long id;
        String title;
        String message;
        boolean read;
        String type;
        LocalDateTime createdAt;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
        public boolean isRead() { return read; }
        public void setRead(boolean read) { this.read = read; }
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    }

    // ─── Category ────────────────────────────────────────────────────────────

    public static class CategoryRequest {
        @NotBlank String name;
        String description;

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
    }

    // ─── Approval / Image / User / Stats responses ───────────────────────────
    // Entities are never returned directly: they contain lazy proxies and password hashes.

    public record ApprovalResponse(Long id, Long eventId, String eventTitle, LocalDate eventDate,
                                   String venue, String category, String organizer,
                                   EventApproval.ApprovalStatus status, String reviewComments,
                                   String reviewedBy, LocalDateTime submittedAt, LocalDateTime reviewedAt) {}

    public record ImageResponse(Long id, Long eventId, String imageUrl, LocalDateTime uploadedAt) {}

    public record UserResponse(Long id, String name, String email, String phone, String department,
                               User.Role role, LocalDateTime createdAt) {}

    public record StatsResponse(long totalUsers, long students, long coordinators, long totalEvents,
                                long upcomingEvents, long pendingApprovals, long totalRegistrations,
                                long certificatesIssued, long feedbackCount) {}

    public record BulkCertificateResponse(int issued, int skipped, java.util.List<CertificateResponse> certificates) {}
}
