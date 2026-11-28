package com.college.events.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "event_approvals")
public class EventApproval {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "event_id", nullable = false, unique = true)
    private Event event;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by")
    private User reviewedBy;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ApprovalStatus status;

    @Column(columnDefinition = "TEXT")
    private String reviewComments;

    private LocalDateTime reviewedAt;

    @Column(nullable = false, updatable = false)
    private LocalDateTime submittedAt;

    @PrePersist
    protected void onCreate() {
        submittedAt = LocalDateTime.now();
        if (status == null) status = ApprovalStatus.PENDING;
    }

    public enum ApprovalStatus { PENDING, APPROVED, REJECTED }

    public EventApproval() {}

    public EventApproval(Long id, Event event, User reviewedBy, ApprovalStatus status,
                         String reviewComments, LocalDateTime reviewedAt, LocalDateTime submittedAt) {
        this.id = id; this.event = event; this.reviewedBy = reviewedBy;
        this.status = status; this.reviewComments = reviewComments;
        this.reviewedAt = reviewedAt; this.submittedAt = submittedAt;
    }

    public static EventApprovalBuilder builder() { return new EventApprovalBuilder(); }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Event getEvent() { return event; }
    public void setEvent(Event event) { this.event = event; }
    public User getReviewedBy() { return reviewedBy; }
    public void setReviewedBy(User reviewedBy) { this.reviewedBy = reviewedBy; }
    public ApprovalStatus getStatus() { return status; }
    public void setStatus(ApprovalStatus status) { this.status = status; }
    public String getReviewComments() { return reviewComments; }
    public void setReviewComments(String reviewComments) { this.reviewComments = reviewComments; }
    public LocalDateTime getReviewedAt() { return reviewedAt; }
    public void setReviewedAt(LocalDateTime reviewedAt) { this.reviewedAt = reviewedAt; }
    public LocalDateTime getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(LocalDateTime submittedAt) { this.submittedAt = submittedAt; }

    public static class EventApprovalBuilder {
        private Long id;
        private Event event;
        private User reviewedBy;
        private ApprovalStatus status;
        private String reviewComments;
        private LocalDateTime reviewedAt;
        private LocalDateTime submittedAt;

        public EventApprovalBuilder id(Long id) { this.id = id; return this; }
        public EventApprovalBuilder event(Event event) { this.event = event; return this; }
        public EventApprovalBuilder reviewedBy(User reviewedBy) { this.reviewedBy = reviewedBy; return this; }
        public EventApprovalBuilder status(ApprovalStatus status) { this.status = status; return this; }
        public EventApprovalBuilder reviewComments(String reviewComments) { this.reviewComments = reviewComments; return this; }
        public EventApprovalBuilder reviewedAt(LocalDateTime reviewedAt) { this.reviewedAt = reviewedAt; return this; }
        public EventApprovalBuilder submittedAt(LocalDateTime submittedAt) { this.submittedAt = submittedAt; return this; }
        public EventApproval build() {
            EventApproval a = new EventApproval();
            a.id = id; a.event = event; a.reviewedBy = reviewedBy; a.status = status;
            a.reviewComments = reviewComments; a.reviewedAt = reviewedAt; a.submittedAt = submittedAt;
            return a;
        }
    }
}
