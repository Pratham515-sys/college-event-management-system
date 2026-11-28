package com.college.events.controller;

import com.college.events.dto.Dtos.ImageResponse;
import com.college.events.model.User;
import com.college.events.service.EventImageService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/events/{eventId}/images")
@RequiredArgsConstructor
public class EventImageController {

    private final EventImageService imageService;

    @GetMapping
    public ResponseEntity<List<ImageResponse>> getImages(@PathVariable Long eventId) {
        return ResponseEntity.ok(imageService.getEventImages(eventId));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('COORDINATOR')")
    public ResponseEntity<ImageResponse> upload(@PathVariable Long eventId,
                                                @RequestParam("file") MultipartFile file,
                                                @AuthenticationPrincipal User user) throws IOException {
        return ResponseEntity.ok(imageService.uploadImage(eventId, file, user));
    }

    @DeleteMapping("/{imageId}")
    @PreAuthorize("hasRole('COORDINATOR')")
    public ResponseEntity<Void> delete(@PathVariable Long eventId,
                                       @PathVariable Long imageId,
                                       @AuthenticationPrincipal User user) {
        imageService.deleteImage(eventId, imageId, user);
        return ResponseEntity.noContent().build();
    }
}
