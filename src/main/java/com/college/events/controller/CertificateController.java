package com.college.events.controller;

import com.college.events.dto.Dtos.BulkCertificateResponse;
import com.college.events.dto.Dtos.CertificateResponse;
import com.college.events.model.User;
import com.college.events.service.CertificateService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/certificates")
@RequiredArgsConstructor
public class CertificateController {

    private final CertificateService certificateService;

    @PostMapping("/registrations/{registrationId}")
    @PreAuthorize("hasAnyRole('COORDINATOR', 'ADMIN')")
    public ResponseEntity<CertificateResponse> issue(@PathVariable Long registrationId,
                                                     @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(certificateService.issueCertificate(registrationId, user));
    }

    /** Issue certificates to all students marked PRESENT for an event. */
    @PostMapping("/events/{eventId}")
    @PreAuthorize("hasAnyRole('COORDINATOR', 'ADMIN')")
    public ResponseEntity<BulkCertificateResponse> issueForEvent(@PathVariable Long eventId,
                                                                 @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(certificateService.issueForEvent(eventId, user));
    }

    @GetMapping("/events/{eventId}")
    @PreAuthorize("hasAnyRole('COORDINATOR', 'ADMIN')")
    public ResponseEntity<List<CertificateResponse>> getEventCertificates(@PathVariable Long eventId,
                                                                          @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(certificateService.getEventCertificates(eventId, user));
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<List<CertificateResponse>> getMyCertificates(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(certificateService.getMyCertificates(user.getId()));
    }

    /** Public: anyone can check that a certificate number is genuine. */
    @GetMapping("/verify/{certNumber}")
    public ResponseEntity<CertificateResponse> verify(@PathVariable String certNumber) {
        return ResponseEntity.ok(certificateService.getByNumber(certNumber));
    }

    /** Downloads the certificate as a PDF. */
    @GetMapping(value = "/{certNumber}/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> downloadPdf(@PathVariable String certNumber, @AuthenticationPrincipal User user) {
        byte[] pdf = certificateService.getPdf(certNumber, user);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline().filename(certNumber + ".pdf").build().toString())
                .body(pdf);
    }
}
