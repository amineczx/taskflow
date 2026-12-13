package com.amine.taskflow.notification;

import com.amine.taskflow.common.exception.ApiException;
import com.amine.taskflow.common.web.PageResponse;
import com.amine.taskflow.notification.dto.NotificationResponse;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class NotificationService {

    private final NotificationRepository notifications;
    private final NotificationMapper mapper;
    private final ApplicationEventPublisher events;

    public void notify(Long recipientId, NotificationType type, Map<String, Object> payload) {
        Notification saved = notifications.saveAndFlush(new Notification(recipientId, type, payload));
        events.publishEvent(new NotificationCreatedEvent(recipientId, mapper.toResponse(saved)));
    }

    @Transactional(readOnly = true)
    public PageResponse<NotificationResponse> list(Long userId, boolean unreadOnly, Pageable pageable) {
        Pageable latestFirst = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
                Sort.by(Sort.Direction.DESC, "createdAt", "id"));
        return PageResponse.of(unreadOnly
                ? notifications.findByRecipientIdAndReadFalse(userId, latestFirst)
                : notifications.findByRecipientId(userId, latestFirst), mapper::toResponse);
    }

    @Transactional(readOnly = true)
    public long unreadCount(Long userId) {
        return notifications.countByRecipientIdAndReadFalse(userId);
    }

    public void markRead(Long userId, Long notificationId) {
        notifications.findByIdAndRecipientId(notificationId, userId)
                .orElseThrow(() -> ApiException.notFound("Notification introuvable"))
                .markRead();
    }

    public void markAllRead(Long userId) {
        notifications.markAllRead(userId);
    }
}
