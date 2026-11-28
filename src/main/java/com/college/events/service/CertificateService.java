package com.college.events.service;

import com.college.events.dto.Dtos.BulkCertificateResponse;
import com.college.events.dto.Dtos.CertificateResponse;
import com.college.events.exception.BusinessException;
import com.college.events.exception.ResourceNotFoundException;
import com.college.events.model.*;
import com.college.events.repository.AttendanceRepository;
import com.college.events.repository.CertificateRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class CertificateService {

    private final CertificateRepository certificateRepository;
    private final AttendanceRepository attendanceRepository;
    private final EventRegistrationService registrationService;
    private final EventService eventService;
    private final NotificationService notificationService;
    private final CertificatePdfGenerator pdfGenerator;

    public CertificateService(CertificateRepository certificateRepository, AttendanceRepository attendanceRepository,
                              EventRegistrationService registrationService, EventService eventService,
                              NotificationService notificationService, CertificatePdfGenerator pdfGenerator) {
        this.certificateRepository = certificateRepository; this.attendanceRepository = attendanceRepository;
        this.registrationService = registrationService; this.eventService = eventService;
        this.notificationService = notificationService; this.pdfGenerator = pdfGenerator;
    }

    @Transactional
    public CertificateResponse issueCertificate(Long registrationId, User issuer) {
        EventRegistration registration = registrationService.findById(registrationId);
        if (!eventService.canManage(registration.getEvent(), issuer))
            throw new BusinessException("Only the event organizer or an admin can issue certificates");
        return toResponse(issue(registration));
    }

    /** Issues certificates to every PRESENT student of the event who doesn't have one yet. */
    @Transactional
    public BulkCertificateResponse issueForEvent(Long eventId, User issuer) {
        Event event = eventService.findById(eventId);
        if (!eventService.canManage(event, issuer))
            throw new BusinessException("Only the event organizer or an admin can issue certificates");

        List<CertificateResponse> issued = new ArrayList<>();
        int skipped = 0;
        for (Attendance a : attendanceRepository.findByEventRegistrationEventId(eventId)) {
            if (a.getStatus() == Attendance.AttendanceStatus.PRESENT
                    && !certificateRepository.existsByEventRegistrationId(a.getEventRegistration().getId())) {
                issued.add(toResponse(issue(a.getEventRegistration())));
            } else {
                skipped++;
            }
        }
        if (issued.isEmpty() && skipped == 0)
            throw new BusinessException("No attendance has been marked for this event yet");
        return new BulkCertificateResponse(issued.size(), skipped, issued);
    }

    private Certificate issue(EventRegistration registration) {
        Long registrationId = registration.getId();
        if (registration.getEvent().getStatus() == Event.EventStatus.CANCELLED)
            throw new BusinessException("Event has been cancelled");

        if (certificateRepository.existsByEventRegistrationId(registrationId))
            throw new BusinessException("Certificate already issued for this registration");

        Attendance attendance = attendanceRepository.findByEventRegistrationId(registrationId)
                .orElseThrow(() -> new BusinessException("No attendance record found"));

        if (attendance.getStatus() != Attendance.AttendanceStatus.PRESENT)
            throw new BusinessException("Student was not present at the event");

        String certNumber = "CERT-" + registration.getEvent().getId() + "-"
                + registration.getStudent().getId() + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        Certificate certificate = certificateRepository.save(Certificate.builder()
                .eventRegistration(registration)
                .certificateNumber(certNumber)
                .issueDate(LocalDate.now())
                .filePath(pdfUrl(certNumber))
                .build());
        registration.setCertificate(certificate);

        notificationService.send(registration.getStudent(),
                "Certificate issued: " + registration.getEvent().getTitle(),
                "Your participation certificate for \"" + registration.getEvent().getTitle()
                        + "\" is ready. Certificate No: " + certNumber
                        + ". Download it from \"My Certificates\".",
                Notification.NotificationType.CERTIFICATE_ISSUED);
        return certificate;
    }

    public List<CertificateResponse> getMyCertificates(Long studentId) {
        return certificateRepository.findByEventRegistrationStudentId(studentId)
                .stream().map(this::toResponse).toList();
    }

    public List<CertificateResponse> getEventCertificates(Long eventId, User user) {
        Event event = eventService.findById(eventId);
        if (!eventService.canManage(event, user))
            throw new BusinessException("Only the event organizer or an admin can view these certificates");
        return certificateRepository.findByEventRegistrationEventId(eventId)
                .stream().map(this::toResponse).toList();
    }

    public CertificateResponse getByNumber(String certNumber) {
        return toResponse(findByNumber(certNumber));
    }

    /** PDF bytes; only the certificate holder, the organizer or an admin may download. */
    public byte[] getPdf(String certNumber, User user) {
        Certificate c = findByNumber(certNumber);
        boolean isOwner = c.getEventRegistration().getStudent().getId().equals(user.getId());
        if (!isOwner && !eventService.canManage(c.getEventRegistration().getEvent(), user))
            throw new BusinessException("You cannot download this certificate");
        return pdfGenerator.generate(c);
    }

    private Certificate findByNumber(String certNumber) {
        return certificateRepository.findByCertificateNumber(certNumber.trim())
                .orElseThrow(() -> new ResourceNotFoundException("Certificate not found: " + certNumber));
    }

    private static String pdfUrl(String certNumber) {
        return "/api/certificates/" + certNumber + "/pdf";
    }

    private CertificateResponse toResponse(Certificate c) {
        Event event = c.getEventRegistration().getEvent();
        CertificateResponse r = new CertificateResponse();
        r.setId(c.getId());
        r.setCertificateNumber(c.getCertificateNumber());
        r.setEventTitle(event.getTitle());
        r.setEventDate(event.getEventDate());
        r.setVenue(event.getVenue());
        r.setOrganizer(event.getOrganizer().getName());
        r.setStudentName(c.getEventRegistration().getStudent().getName());
        r.setIssueDate(c.getIssueDate());
        r.setFilePath(pdfUrl(c.getCertificateNumber()));
        return r;
    }
}
