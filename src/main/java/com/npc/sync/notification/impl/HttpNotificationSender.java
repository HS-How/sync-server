package com.npc.sync.notification.impl;

import com.npc.sync.notification.NotificationSender;
import com.npc.sync.util.HttpRequestUtil;
import java.util.concurrent.CompletableFuture;

import org.springframework.stereotype.Component;

@Component
public class HttpNotificationSender implements NotificationSender {
    @Override
    public CompletableFuture<String> sendNotification(String url, String jsonBody) {
        return HttpRequestUtil.sendPostRequestAsync(url, jsonBody);
    }
}
