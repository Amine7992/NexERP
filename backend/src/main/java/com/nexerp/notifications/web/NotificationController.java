package com.nexerp.notifications.web;

import com.nexerp.common.exception.ApiException;
import com.nexerp.common.security.CurrentUser;
import com.nexerp.common.web.PageResponse;
import com.nexerp.notifications.service.NotificationService;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Every endpoint here operates on the caller's own notifications only, so
 * (like /api/v1/auth/sessions) it's gated purely by authentication -
 * SecurityConfig's `anyRequest().authenticated()` catch-all - rather than a
 * specific permission code.
 */
@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public PageResponse<NotificationResponse> list(
            @RequestParam(required = false, defaultValue = "false") boolean unreadOnly,
            @PageableDefault(size = 25, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return PageResponse.of(notificationService.list(currentUserId(), unreadOnly, pageable), NotificationResponse::from);
    }

    @GetMapping("/unread-count")
    public long unreadCount() {
        return notificationService.unreadCount(currentUserId());
    }

    @PostMapping("/{id}/read")
    public NotificationResponse markRead(@PathVariable UUID id) {
        return NotificationResponse.from(notificationService.markRead(currentUserId(), id));
    }

    @PostMapping("/read-all")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markAllRead() {
        notificationService.markAllRead(currentUserId());
    }

    private UUID currentUserId() {
        return CurrentUser.id().orElseThrow(() -> ApiException.unauthorized("Authentication required"));
    }
}
