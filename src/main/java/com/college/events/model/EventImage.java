package com.college.events.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "event_images")
public class EventImage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "event_id", nullable = false)
    private Event event;

    @Column(nullable = false)
    private String imageUrl;

    @Column(nullable = false, updatable = false)
    private LocalDateTime uploadedAt;

    @PrePersist
    protected void onCreate() {
        uploadedAt = LocalDateTime.now();
    }

    public EventImage() {}

    public EventImage(Long id, Event event, String imageUrl, LocalDateTime uploadedAt) {
        this.id = id; this.event = event; this.imageUrl = imageUrl; this.uploadedAt = uploadedAt;
    }

    public static EventImageBuilder builder() { return new EventImageBuilder(); }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Event getEvent() { return event; }
    public void setEvent(Event event) { this.event = event; }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    public LocalDateTime getUploadedAt() { return uploadedAt; }
    public void setUploadedAt(LocalDateTime uploadedAt) { this.uploadedAt = uploadedAt; }

    public static class EventImageBuilder {
        private Long id;
        private Event event;
        private String imageUrl;
        private LocalDateTime uploadedAt;

        public EventImageBuilder id(Long id) { this.id = id; return this; }
        public EventImageBuilder event(Event event) { this.event = event; return this; }
        public EventImageBuilder imageUrl(String imageUrl) { this.imageUrl = imageUrl; return this; }
        public EventImageBuilder uploadedAt(LocalDateTime uploadedAt) { this.uploadedAt = uploadedAt; return this; }
        public EventImage build() {
            EventImage e = new EventImage();
            e.id = id; e.event = event; e.imageUrl = imageUrl; e.uploadedAt = uploadedAt;
            return e;
        }
    }
}
