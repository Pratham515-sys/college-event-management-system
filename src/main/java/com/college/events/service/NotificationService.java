package com.college.events.service;

import com.college.events.dto.Dtos.NotificationResponse;
import com.college.events.exception.BusinessException;
import com.college.events.exception.ResourceNotFoundException;
import com.college.events.model.Notification;
import com.college.events.model.User;
import com.college.events.repository.NotificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final EmailService emailService;

    public NotificationService(NotificationRepository notificationRepository, EmailService emailService) {
        this.notificationRepository = notificationRepository;
        this.emailService = emailService;
    }

    /** Stores an in-app notification and (if mail is enabled) also emails it. */
    public void send(User recipient, String title, String message, Notification.NotificationType type) {
        notificationRepository.save(Notification.builder()
                .recipient(recipient)
                .title(title)
                .message(message)
                .type(type)
                .build());
        emailService.send(recipient.getEmail(), title, "Hi " + recipient.getName() + ",\n\n" + message);
    }

    public List<NotificationResponse> getUserNotifications(Long userId) {
        return notificationRepository.findByRecipientIdOrderByCreatedAtDesc(userId)
                .stream().map(this::toResponse).toList();
    }

    public long getUnreadCount(Long userId) {
        return notificationRepository.countByRecipientIdAndReadFalse(userId);
    }

    @Transactional
    public void markAllAsRead(Long userId) {
        notificationRepository.markAllAsRead(userId);
    }

    @Transactional
    public void markAsRead(Long notificationId, User user) {
        Notification n = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));
        if (!n.getRecipient().getId().equals(user.getId()))
            throw new BusinessException("Not your notification");
        n.setRead(true);
        notificationRepository.save(n);
    }

    private NotificationResponse toResponse(Notification n) {
        NotificationResponse r = new NotificationResponse();
        r.setId(n.getId());
        r.setTitle(n.getTitle());
        r.setMessage(n.getMessage());
        r.setRead(n.isRead());
        r.setType(n.getType() != null ? n.getType().name() : null);
        r.setCreatedAt(n.getCreatedAt());
        return r;
    }
}
