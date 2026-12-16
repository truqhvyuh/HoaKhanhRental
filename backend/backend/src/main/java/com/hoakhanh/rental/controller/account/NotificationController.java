package com.hoakhanh.rental.controller.account;

import com.hoakhanh.rental.model.dto.account.NotificationDtos;
import com.hoakhanh.rental.service.account.NotificationService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
public class NotificationController {

    private final NotificationService service;

    public NotificationController(NotificationService service) {
        this.service = service;
    }

    @GetMapping("/api/v1/notifications")
    public NotificationDtos.Inbox inbox(@AuthenticationPrincipal Jwt jwt) {
        return service.inbox(jwt);
    }

    @GetMapping("/api/v1/notifications/unread-count")
    public NotificationDtos.UnreadCount unreadCount(
            @AuthenticationPrincipal Jwt jwt) {
        return service.unreadCount(jwt);
    }

    @PatchMapping("/api/v1/notifications/{id}/read")
    public NotificationDtos.Item markRead(
            @PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return service.markRead(id, jwt);
    }

    @PatchMapping("/api/v1/notifications/read-all")
    public NotificationDtos.UnreadCount markAllRead(
            @AuthenticationPrincipal Jwt jwt) {
        return service.markAllRead(jwt);
    }
}
