package com.npc.sync.notification;

import java.util.concurrent.CompletableFuture;

public interface NotificationSender {
    CompletableFuture<String> sendNotification(String url, String jsonBody);
}