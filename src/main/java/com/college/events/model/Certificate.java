package com.college.events.model;

import jakarta.persistence.*;

import java.time.LocalDate;

@Entity
@Table(name = "certificates")
public class Certificate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "registration_id", nullable = false, unique = true)
    private EventRegistration eventRegistration;

    @Column(nullable = false, unique = true)
    private String certificateNumber;

    @Column(nullable = false)
    private LocalDate issueDate;

    private String filePath;

    public Certificate() {}

    public Certificate(Long id, EventRegistration eventRegistration, String certificateNumber,
                       LocalDate issueDate, String filePath) {
        this.id = id; this.eventRegistration = eventRegistration;
        this.certificateNumber = certificateNumber; this.issueDate = issueDate; this.filePath = filePath;
    }

    public static CertificateBuilder builder() { return new CertificateBuilder(); }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public EventRegistration getEventRegistration() { return eventRegistration; }
    public void setEventRegistration(EventRegistration eventRegistration) { this.eventRegistration = eventRegistration; }
    public String getCertificateNumber() { return certificateNumber; }
    public void setCertificateNumber(String certificateNumber) { this.certificateNumber = certificateNumber; }
    public LocalDate getIssueDate() { return issueDate; }
    public void setIssueDate(LocalDate issueDate) { this.issueDate = issueDate; }
    public String getFilePath() { return filePath; }
    public void setFilePath(String filePath) { this.filePath = filePath; }

    public static class CertificateBuilder {
        private Long id;
        private EventRegistration eventRegistration;
        private String certificateNumber;
        private LocalDate issueDate;
        private String filePath;

        public CertificateBuilder id(Long id) { this.id = id; return this; }
        public CertificateBuilder eventRegistration(EventRegistration eventRegistration) { this.eventRegistration = eventRegistration; return this; }
        public CertificateBuilder certificateNumber(String certificateNumber) { this.certificateNumber = certificateNumber; return this; }
        public CertificateBuilder issueDate(LocalDate issueDate) { this.issueDate = issueDate; return this; }
        public CertificateBuilder filePath(String filePath) { this.filePath = filePath; return this; }
        public Certificate build() {
            Certificate c = new Certificate();
            c.id = id; c.eventRegistration = eventRegistration;
            c.certificateNumber = certificateNumber; c.issueDate = issueDate; c.filePath = filePath;
            return c;
        }
    }
}
