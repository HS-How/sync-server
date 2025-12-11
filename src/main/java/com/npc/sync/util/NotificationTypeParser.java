package com.npc.sync.util;

import com.npc.sync.entity.NotificationEntity;
import java.util.Arrays;

public class NotificationTypeParser {

    public static NotificationEntity.NotificationTypeEnum parseNotificationType(Object type) {
        try {
            if (type instanceof Integer) {
                int value = (Integer) type;
                return Arrays.stream(NotificationEntity.NotificationTypeEnum.values())
                        .filter(e -> e.getValue() == value)
                        .findFirst()
                        .orElseThrow(() -> new IllegalArgumentException("无效的通知类型值: " + value));
            } else if (type instanceof String) {
                return NotificationEntity.NotificationTypeEnum.valueOf((String) type);
            } else {
                throw new IllegalArgumentException("无效的通知类型: " + type);
            }
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("解析通知类型时出错: " + e.getMessage());
        } catch (Exception e) {
            throw new RuntimeException("解析通知类型时发生未知错误", e);
        }
    }
}
