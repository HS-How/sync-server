package com.npc.sync.service;

import java.util.List;

import com.npc.sync.entity.NotificationEntity;

public interface NotificationEntityService {
    void insertNotificationEntities(List<NotificationEntity> notificationEntities);
    void deleteNotificationEntity(String uniqueId, List<NotificationEntity.NotificationTypeEnum> types);
    List<NotificationEntity> getNotificationsByType(NotificationEntity.NotificationTypeEnum type);
    void syncNotificationsToRedis();
}
