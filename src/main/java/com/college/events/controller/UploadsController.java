package com.college.events.controller;

import com.college.events.exception.ResourceNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Serves uploaded event images, e.g. GET /uploads/events/5/abc.jpg (public). */
@RestController
public class UploadsController {

    private final Path uploadRoot;

    public UploadsController(@Value("${app.upload-dir:uploads}") String uploadDir) {
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    @GetMapping("/uploads/**")
    public ResponseEntity<Resource> serve(HttpServletRequest request) {
        String relative = request.getRequestURI().substring(request.getContextPath().length() + "/uploads/".length());
        Path file = uploadRoot.resolve(relative).normalize();

        // Block "../" tricks that try to read files outside the upload folder
        if (!file.startsWith(uploadRoot) || !Files.isRegularFile(file))
            throw new ResourceNotFoundException("File not found");

        MediaType type = MediaTypeFactory.getMediaType(file.getFileName().toString())
                .orElse(MediaType.APPLICATION_OCTET_STREAM);
        return ResponseEntity.ok()
                .contentType(type)
                .cacheControl(CacheControl.maxAge(7, TimeUnit.DAYS))
                .body(new FileSystemResource(file));
    }
}
