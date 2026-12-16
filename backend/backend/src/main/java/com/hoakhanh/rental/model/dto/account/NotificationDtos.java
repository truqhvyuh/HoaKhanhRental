package com.hoakhanh.rental.model.dto.account;

import java.time.OffsetDateTime;
import java.util.List;

public final class NotificationDtos {
    private NotificationDtos() {}

    public record Item(
            Long id, String type, String title, String body,
            String link, boolean read, OffsetDateTime createdAt
    ) {}

    public record Inbox(List<Item> items, long unreadCount) {}

    public record UnreadCount(long unreadCount) {}
}
