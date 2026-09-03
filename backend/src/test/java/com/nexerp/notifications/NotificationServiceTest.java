package com.nexerp.notifications;

import com.nexerp.common.exception.ApiException;
import com.nexerp.notifications.domain.Notification;
import com.nexerp.notifications.domain.NotificationType;
import com.nexerp.notifications.service.NotificationService;
import com.nexerp.users.domain.User;
import com.nexerp.users.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Exercises the notification inbox: persistence, the unread count, the
 * read/read-all transitions, and - critically - that a user can never mark
 * another user's notification as read.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class NotificationServiceTest {

    @Autowired
    private NotificationService notificationService;
    @Autowired
    private UserRepository userRepository;

    private UUID userId;
    private UUID otherUserId;

    @BeforeEach
    void seed() {
        userId = userRepository.save(new User("notify-" + UUID.randomUUID() + "@example.com", "hash", "A", "User")).getId();
        otherUserId = userRepository.save(new User("other-" + UUID.randomUUID() + "@example.com", "hash", "B", "User")).getId();
    }

    @Test
    void notify_persistsAndIsListedUnread() {
        notificationService.notify(userId, NotificationType.EXPENSE_APPROVED, "Title", "Message", null);

        var page = notificationService.list(userId, false, Pageable.unpaged());
        assertThat(page.getContent()).hasSize(1);
        assertThat(page.getContent().get(0).getReadAt()).isNull();
        assertThat(notificationService.unreadCount(userId)).isEqualTo(1);
    }

    @Test
    void markRead_setsReadAtAndDropsFromUnreadCount() {
        Notification notification = notificationService.notify(userId, NotificationType.EXPENSE_APPROVED, "Title",
                "Message", null);

        notificationService.markRead(userId, notification.getId());

        assertThat(notification.getReadAt()).isNotNull();
        assertThat(notificationService.unreadCount(userId)).isZero();
    }

    @Test
    void markRead_forAnotherUsersNotification_isRejected() {
        Notification notification = notificationService.notify(userId, NotificationType.EXPENSE_APPROVED, "Title",
                "Message", null);

        assertThatThrownBy(() -> notificationService.markRead(otherUserId, notification.getId()))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("not found");
    }

    @Test
    void markAllRead_clearsEveryUnreadNotificationForThatUserOnly() {
        notificationService.notify(userId, NotificationType.EXPENSE_APPROVED, "Title", "Message", null);
        notificationService.notify(userId, NotificationType.EXPENSE_REJECTED, "Title", "Message", null);
        notificationService.notify(otherUserId, NotificationType.EXPENSE_APPROVED, "Title", "Message", null);

        notificationService.markAllRead(userId);

        assertThat(notificationService.unreadCount(userId)).isZero();
        assertThat(notificationService.unreadCount(otherUserId)).isEqualTo(1);
    }

    @Test
    void list_unreadOnly_excludesReadNotifications() {
        Notification first = notificationService.notify(userId, NotificationType.EXPENSE_APPROVED, "Title", "Message", null);
        notificationService.notify(userId, NotificationType.EXPENSE_REJECTED, "Title", "Message", null);
        notificationService.markRead(userId, first.getId());

        var page = notificationService.list(userId, true, Pageable.unpaged());

        assertThat(page.getContent()).hasSize(1);
        assertThat(page.getContent().get(0).getType()).isEqualTo(NotificationType.EXPENSE_REJECTED);
    }
}
