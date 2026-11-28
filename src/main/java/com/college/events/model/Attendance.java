package com.college.events.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "attendance")
public class Attendance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "registration_id", nullable = false, unique = true)
    private EventRegistration eventRegistration;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AttendanceStatus status;

    private LocalDateTime markedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "marked_by")
    private User markedBy;

    @Enumerated(EnumType.STRING)
    private CheckInMethod checkInMethod;

    public enum AttendanceStatus { PRESENT, ABSENT }
    public enum CheckInMethod { MANUAL, QR_CODE }

    public Attendance() {}

    public static AttendanceBuilder builder() { return new AttendanceBuilder(); }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public EventRegistration getEventRegistration() { return eventRegistration; }
    public void setEventRegistration(EventRegistration eventRegistration) { this.eventRegistration = eventRegistration; }
    public AttendanceStatus getStatus() { return status; }
    public void setStatus(AttendanceStatus status) { this.status = status; }
    public LocalDateTime getMarkedAt() { return markedAt; }
    public void setMarkedAt(LocalDateTime markedAt) { this.markedAt = markedAt; }
    public User getMarkedBy() { return markedBy; }
    public void setMarkedBy(User markedBy) { this.markedBy = markedBy; }
    public CheckInMethod getCheckInMethod() { return checkInMethod; }
    public void setCheckInMethod(CheckInMethod checkInMethod) { this.checkInMethod = checkInMethod; }

    public static class AttendanceBuilder {
        private Long id;
        private EventRegistration eventRegistration;
        private AttendanceStatus status;
        private LocalDateTime markedAt;
        private User markedBy;
        private CheckInMethod checkInMethod;

        public AttendanceBuilder id(Long id) { this.id = id; return this; }
        public AttendanceBuilder eventRegistration(EventRegistration eventRegistration) { this.eventRegistration = eventRegistration; return this; }
        public AttendanceBuilder status(AttendanceStatus status) { this.status = status; return this; }
        public AttendanceBuilder markedAt(LocalDateTime markedAt) { this.markedAt = markedAt; return this; }
        public AttendanceBuilder markedBy(User markedBy) { this.markedBy = markedBy; return this; }
        public AttendanceBuilder checkInMethod(CheckInMethod checkInMethod) { this.checkInMethod = checkInMethod; return this; }
        public Attendance build() {
            Attendance a = new Attendance();
            a.id = id; a.eventRegistration = eventRegistration; a.status = status;
            a.markedAt = markedAt; a.markedBy = markedBy; a.checkInMethod = checkInMethod;
            return a;
        }
    }
}
