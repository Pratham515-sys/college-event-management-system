package com.college.events.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "notifications")
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "recipient_id", nullable = false)
    private User recipient;

    @Column(nullable = false)
    private String title;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String message;

    // "read" is a reserved word in MySQL, so the column must have a different name
    @Column(name = "is_read", nullable = false)
    private boolean read = false;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Enumerated(EnumType.STRING)
    private NotificationType type;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }

    public enum NotificationType {
        REGISTRATION_SUCCESS, EVENT_REMINDER, EVENT_CANCELLED, SCHEDULE_CHANGED, CERTIFICATE_ISSUED
    }

    public Notification() {}

    public Notification(Long id, User recipient, String title, String message, boolean read, LocalDateTime createdAt, NotificationType type) {
        this.id = id;
        this.recipient = recipient;
        this.title = title;
        this.message = message;
        this.read = read;
        this.createdAt = createdAt;
        this.type = type;
    }

    public static NotificationBuilder builder() { return new NotificationBuilder(); }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public User getRecipient() { return recipient; }
    public void setRecipient(User recipient) { this.recipient = recipient; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public boolean isRead() { return read; }
    public void setRead(boolean read) { this.read = read; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public NotificationType getType() { return type; }
    public void setType(NotificationType type) { this.type = type; }

    public static class NotificationBuilder {
        private Long id;
        private User recipient;
        private String title;
        private String message;
        private boolean read = false;
        private LocalDateTime createdAt;
        private NotificationType type;

        public NotificationBuilder id(Long id) { this.id = id; return this; }
        public NotificationBuilder recipient(User recipient) { this.recipient = recipient; return this; }
        public NotificationBuilder title(String title) { this.title = title; return this; }
        public NotificationBuilder message(String message) { this.message = message; return this; }
        public NotificationBuilder read(boolean read) { this.read = read; return this; }
        public NotificationBuilder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }
        public NotificationBuilder type(NotificationType type) { this.type = type; return this; }
        public Notification build() {
            Notification n = new Notification();
            n.id = id; n.recipient = recipient; n.title = title;
            n.message = message; n.read = read; n.createdAt = createdAt; n.type = type;
            return n;
        }
    }
}
