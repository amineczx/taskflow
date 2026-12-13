package com.amine.taskflow.notification;

import com.amine.taskflow.notification.dto.NotificationResponse;
import org.mapstruct.Mapper;

@Mapper
public interface NotificationMapper {

    NotificationResponse toResponse(Notification notification);
}
