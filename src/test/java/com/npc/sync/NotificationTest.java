package com.npc.sync;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.npc.sync.entity.NotificationEntity;
import com.npc.sync.notification.NotificationService;
@SpringBootTest
public class NotificationTest {
    @Autowired
    private NotificationService notificationService;

    @Test
    public void testSendNotification() {
        notificationService.sendNotificationAsync("testUser", "testProject", "testRootPath", "testFilepath",
                NotificationEntity.NotificationTypeEnum.UPDATE, "testMessageVer", null, null);
    }

    @Test
    public void testSendNotificationAsync() throws Exception {
        CompletableFuture<Void> future = notificationService.sendNotificationAsync("testUser", "testProject",
                "testRootPath", "testFilepath", NotificationEntity.NotificationTypeEnum.UPDATE, "testMessageVer",
                null, null);

        try {
            future.get(5, TimeUnit.SECONDS); // 等待异步操作完成，最多等待5秒
            System.out.println(Thread.currentThread().getName() + "：通知发送完成");
        } catch (TimeoutException e) {
            System.out.println(Thread.currentThread().getName() + "：通知发送超时");
        } catch (ExecutionException e) {
            System.out.println(Thread.currentThread().getName() + "：通知发送失败: " + e.getCause().getMessage());
        }
    }
}
