package com.npc.sync.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import com.baomidou.mybatisplus.annotation.EnumValue;

import lombok.Data;

@Data
@TableName("public.npc_notification_service")
public class NotificationEntity {

    public enum NotificationTypeEnum {
        DELETE(1), UPDATE(2), CREATE(3), FULL(4), REMOVE(5);

        @EnumValue
        private final int value;

        NotificationTypeEnum(int value) {
            this.value = value;
        }

        public int getValue() {
            return value;
        }
    }

    public enum NotificationStatusEnum {
        REGISTERED(1), UNREGISTERED(2);

        @EnumValue
        private final int value;

        NotificationStatusEnum(int value) {
            this.value = value;
        }

        public int getValue() {
            return value;
        }
    }

    @TableId
    private Integer id;
    private Boolean https = false; // 默认为false，表示HTTP
    private String uniqueId;
    private String address;
    private Integer port;
    private NotificationTypeEnum notificationType;
    private NotificationStatusEnum notificationStatus = NotificationStatusEnum.REGISTERED;
}
