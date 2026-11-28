package com.college.events.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableAsync        // emails are sent in the background so requests stay fast
@EnableScheduling   // daily job that marks past events as COMPLETED
public class WebConfig {
    // Uploaded files are served by UploadsController (works with non-ASCII folder paths).
}
