package com.amine.taskflow.notification;

import com.amine.taskflow.notification.dto.NotificationResponse;

/** Pushed to the recipient once the notification is committed. */
public record NotificationCreatedEvent(Long recipientId, NotificationResponse notification) {
}
