package com.college.events.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "event_registrations",
       uniqueConstraints = @UniqueConstraint(columnNames = {"student_id", "event_id"}))
public class EventRegistration {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "event_id", nullable = false)
    private Event event;

    @Column(nullable = false, updatable = false)
    private LocalDateTime registrationDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RegistrationStatus status;

    @OneToOne(mappedBy = "eventRegistration", cascade = CascadeType.ALL)
    private Attendance attendance;

    @OneToOne(mappedBy = "eventRegistration", cascade = CascadeType.ALL)
    private Certificate certificate;

    @PrePersist
    protected void onCreate() {
        registrationDate = LocalDateTime.now();
        if (status == null) status = RegistrationStatus.REGISTERED;
    }

    public enum RegistrationStatus { REGISTERED, CANCELLED, WAITLISTED }

    public EventRegistration() {}

    public static EventRegistrationBuilder builder() { return new EventRegistrationBuilder(); }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public User getStudent() { return student; }
    public void setStudent(User student) { this.student = student; }
    public Event getEvent() { return event; }
    public void setEvent(Event event) { this.event = event; }
    public LocalDateTime getRegistrationDate() { return registrationDate; }
    public void setRegistrationDate(LocalDateTime registrationDate) { this.registrationDate = registrationDate; }
    public RegistrationStatus getStatus() { return status; }
    public void setStatus(RegistrationStatus status) { this.status = status; }
    public Attendance getAttendance() { return attendance; }
    public void setAttendance(Attendance attendance) { this.attendance = attendance; }
    public Certificate getCertificate() { return certificate; }
    public void setCertificate(Certificate certificate) { this.certificate = certificate; }

    public static class EventRegistrationBuilder {
        private Long id;
        private User student;
        private Event event;
        private RegistrationStatus status;

        public EventRegistrationBuilder id(Long id) { this.id = id; return this; }
        public EventRegistrationBuilder student(User student) { this.student = student; return this; }
        public EventRegistrationBuilder event(Event event) { this.event = event; return this; }
        public EventRegistrationBuilder status(RegistrationStatus status) { this.status = status; return this; }
        public EventRegistration build() {
            EventRegistration r = new EventRegistration();
            r.id = id; r.student = student; r.event = event; r.status = status;
            return r;
        }
    }
}
