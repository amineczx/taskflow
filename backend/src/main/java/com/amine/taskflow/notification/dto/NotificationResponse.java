package com.amine.taskflow.notification.dto;

import com.amine.taskflow.notification.NotificationType;
import java.time.Instant;
import java.util.Map;

public record NotificationResponse(Long id, NotificationType type, Map<String, Object> payload, boolean read,
        Instant createdAt) {
}
