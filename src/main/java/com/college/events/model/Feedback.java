package com.college.events.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import java.time.LocalDateTime;

@Entity
@Table(name = "feedback",
       uniqueConstraints = @UniqueConstraint(columnNames = {"student_id", "event_id"}))
public class Feedback {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "event_id", nullable = false)
    private Event event;

    @Min(1) @Max(5)
    @Column(nullable = false)
    private int rating;

    @Column(columnDefinition = "TEXT")
    private String comments;

    @Column(nullable = false, updatable = false)
    private LocalDateTime submittedAt;

    @PrePersist
    protected void onCreate() {
        submittedAt = LocalDateTime.now();
    }

    public Feedback() {}

    public static FeedbackBuilder builder() { return new FeedbackBuilder(); }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public User getStudent() { return student; }
    public void setStudent(User student) { this.student = student; }
    public Event getEvent() { return event; }
    public void setEvent(Event event) { this.event = event; }
    public int getRating() { return rating; }
    public void setRating(int rating) { this.rating = rating; }
    public String getComments() { return comments; }
    public void setComments(String comments) { this.comments = comments; }
    public LocalDateTime getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(LocalDateTime submittedAt) { this.submittedAt = submittedAt; }

    public static class FeedbackBuilder {
        private Long id;
        private User student;
        private Event event;
        private int rating;
        private String comments;

        public FeedbackBuilder id(Long id) { this.id = id; return this; }
        public FeedbackBuilder student(User student) { this.student = student; return this; }
        public FeedbackBuilder event(Event event) { this.event = event; return this; }
        public FeedbackBuilder rating(int rating) { this.rating = rating; return this; }
        public FeedbackBuilder comments(String comments) { this.comments = comments; return this; }
        public Feedback build() {
            Feedback f = new Feedback();
            f.id = id; f.student = student; f.event = event; f.rating = rating; f.comments = comments;
            return f;
        }
    }
}
