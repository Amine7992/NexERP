package com.nexerp.notifications.service;

import com.nexerp.common.exception.ApiException;
import com.nexerp.notifications.domain.Notification;
import com.nexerp.notifications.domain.NotificationType;
import com.nexerp.notifications.repository.NotificationRepository;
import com.nexerp.notifications.web.NotificationResponse;
import com.nexerp.users.service.UserService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

/**
 * Owns the per-user notification inbox. notify() is called only from real
 * triggers elsewhere in the codebase (ExpenseService, EmployeeService) -
 * there is deliberately no "create a notification" endpoint, so this inbox
 * can never hold an entry that doesn't correspond to something real.
 * Every notify() both persists the row and pushes it live over the user's
 * private STOMP queue; a client that isn't connected simply picks it up
 * on next login via the REST list endpoint.
 */
@Service
@Transactional
public class NotificationService {

    private static final String USER_QUEUE = "/queue/notifications";

    private final NotificationRepository notificationRepository;
    private final UserService userService;
    private final SimpMessagingTemplate messagingTemplate;

    public NotificationService(NotificationRepository notificationRepository, UserService userService,
                                SimpMessagingTemplate messagingTemplate) {
        this.notificationRepository = notificationRepository;
        this.userService = userService;
        this.messagingTemplate = messagingTemplate;
    }

    public Notification notify(UUID userId, NotificationType type, String title, String message, String link) {
        Notification saved = notificationRepository.save(new Notification(userId, type, title, message, link));
        String email = userService.get(userId).getEmail();
        messagingTemplate.convertAndSendToUser(email, USER_QUEUE, NotificationResponse.from(saved));
        return saved;
    }

    @Transactional(readOnly = true)
    public Page<Notification> list(UUID userId, boolean unreadOnly, Pageable pageable) {
        return unreadOnly
                ? notificationRepository.findByUserIdAndReadAtIsNullOrderByCreatedAtDesc(userId, pageable)
                : notificationRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable);
    }

    @Transactional(readOnly = true)
    public long unreadCount(UUID userId) {
        return notificationRepository.countByUserIdAndReadAtIsNull(userId);
    }

    public Notification markRead(UUID userId, UUID notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
                .filter(n -> n.getUserId().equals(userId))
                .orElseThrow(() -> ApiException.notFound("Notification not found"));
        notification.markRead();
        return notification;
    }

    public void markAllRead(UUID userId) {
        notificationRepository.markAllRead(userId, Instant.now());
    }
}
