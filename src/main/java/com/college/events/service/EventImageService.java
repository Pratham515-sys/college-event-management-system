package com.college.events.service;

import com.college.events.dto.Dtos.ImageResponse;
import com.college.events.exception.BusinessException;
import com.college.events.exception.ResourceNotFoundException;
import com.college.events.model.Event;
import com.college.events.model.EventImage;
import com.college.events.model.User;
import com.college.events.repository.EventImageRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class EventImageService {

    private static final Logger log = LoggerFactory.getLogger(EventImageService.class);
    private static final Map<String, String> ALLOWED_TYPES = Map.of(
            "image/jpeg", ".jpg", "image/png", ".png", "image/gif", ".gif", "image/webp", ".webp");

    private final EventImageRepository imageRepository;
    private final EventService eventService;
    private final Path uploadRoot;

    public EventImageService(EventImageRepository imageRepository, EventService eventService,
                             @Value("${app.upload-dir:uploads}") String uploadDir) {
        this.imageRepository = imageRepository;
        this.eventService = eventService;
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    @Transactional
    public ImageResponse uploadImage(Long eventId, MultipartFile file, User coordinator) throws IOException {
        Event event = eventService.findById(eventId);

        if (!event.getOrganizer().getId().equals(coordinator.getId()))
            throw new BusinessException("Only the event organizer can upload images");
        if (file == null || file.isEmpty())
            throw new BusinessException("Please choose an image to upload");

        String extension = ALLOWED_TYPES.get(file.getContentType());
        if (extension == null)
            throw new BusinessException("Only JPG, PNG, GIF or WEBP images are allowed");

        // Never trust the client's filename (could contain "../"); generate our own
        String filename = UUID.randomUUID() + extension;
        String relative = "events/" + eventId + "/" + filename;
        Path target = uploadRoot.resolve(relative).normalize();
        Files.createDirectories(target.getParent());
        try (InputStream in = file.getInputStream()) {
            Files.copy(in, target);
        }

        EventImage image = imageRepository.save(EventImage.builder()
                .event(event)
                .imageUrl("uploads/" + relative)   // served at /uploads/** by WebConfig
                .build());
        return toResponse(image);
    }

    public List<ImageResponse> getEventImages(Long eventId) {
        return imageRepository.findByEventIdOrderByUploadedAtAsc(eventId).stream().map(this::toResponse).toList();
    }

    @Transactional
    public void deleteImage(Long eventId, Long imageId, User coordinator) {
        EventImage image = imageRepository.findById(imageId)
                .orElseThrow(() -> new ResourceNotFoundException("Image not found"));

        if (!image.getEvent().getId().equals(eventId))
            throw new ResourceNotFoundException("Image not found for this event");
        if (!image.getEvent().getOrganizer().getId().equals(coordinator.getId()))
            throw new BusinessException("Only the event organizer can delete images");

        imageRepository.delete(image);

        String url = image.getImageUrl();
        if (url.startsWith("uploads/")) {
            Path file = uploadRoot.resolve(url.substring("uploads/".length())).normalize();
            try {
                if (file.startsWith(uploadRoot)) Files.deleteIfExists(file);
            } catch (IOException e) {
                log.warn("Could not delete image file {}: {}", file, e.getMessage());
            }
        }
    }

    private ImageResponse toResponse(EventImage i) {
        return new ImageResponse(i.getId(), i.getEvent().getId(), "/" + i.getImageUrl(), i.getUploadedAt());
    }
}
