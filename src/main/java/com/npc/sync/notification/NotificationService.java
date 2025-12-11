package com.npc.sync.notification;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.scheduling.annotation.Async;
import com.alibaba.fastjson2.JSON;
import com.npc.sync.entity.NotificationEntity;
import com.npc.sync.util.RedisUtil;

import com.alibaba.fastjson2.JSONArray;
import java.util.stream.Collectors;

@Service
public class NotificationService {
    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    @Autowired
    private RedisUtil redisUtil;

    @Autowired
    private NotificationSender notificationSender;

    @Value("${sync.notification.service-urls}")
    private List<String> notificationUrls;

    @Async("notificationTaskExecutor")
    public CompletableFuture<Void> sendNotificationAsync(String userId, String projectId, String rootPath,
            String filepath, NotificationEntity.NotificationTypeEnum notificationType, String messageVer,
            String groupId, String timestamp) {
        try {
            Map<String, Object> requestBody = createRequestBody(userId, projectId, rootPath, filepath, notificationType,
                    messageVer, groupId, timestamp);
            String jsonBody = JSON.toJSONString(requestBody);
            List<String> addressPortList = getAddressPortListFromRedis(notificationType);
            return sendNotificationToAddresses(jsonBody, addressPortList);
        } catch (Exception e) {
            log.error("异步发送通知时发生错误", e);
            return CompletableFuture.completedFuture(null);
        }
    }

    private Map<String, Object> createRequestBody(String userId, String projectId, String rootPath, String filepath,
            NotificationEntity.NotificationTypeEnum notificationType, String messageVer, String groupId,
            String timestamp) {
        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("UserID", userId);
        requestBody.put("ProjectID", projectId);
        requestBody.put("RootPath", rootPath);
        requestBody.put("Path", filepath);
        requestBody.put("Operation", notificationType.getValue());
        requestBody.put("MessageVer", messageVer);
        requestBody.putIfAbsent("GroupID", groupId);
        requestBody.putIfAbsent("Timestamp", timestamp);
        return requestBody;
    }

    private List<String> getAddressPortListFromRedis(NotificationEntity.NotificationTypeEnum notificationType) {
        String redisKey = "notifications:" + notificationType.name();
        String jsonAddressPortList = (String) redisUtil.get(redisKey);
        Set<String> uniqueAddressPortSet = new HashSet<>();

        if(notificationUrls != null && !notificationUrls.isEmpty()){
            uniqueAddressPortSet.addAll(notificationUrls);
        }

        if(jsonAddressPortList != null && !jsonAddressPortList.isEmpty()){
            uniqueAddressPortSet.addAll(JSONArray.parseArray(jsonAddressPortList, String.class));
        }

        if(uniqueAddressPortSet.isEmpty()){
            return List.of();
        }

        return new ArrayList<>(uniqueAddressPortSet);
    }

    private CompletableFuture<Void> sendNotificationToAddresses(String jsonBody, List<String> addressPortList) {
        if (addressPortList.isEmpty()) {
            log.warn("地址列表为空，没有通知被发送");
            return CompletableFuture.completedFuture(null);
        }

        List<CompletableFuture<String>> futures = addressPortList.stream()
            .map(addressPort -> {
                String fullUrl = addressPort + "/sync/notify";
                return notificationSender.sendNotification(fullUrl, jsonBody)
                    .thenApply(result -> {
                        log.info("成功发送通知到 {}", addressPort);
                        return result;
                    })
                    .exceptionally(e -> {
                        log.error("发送通知到 {} 时出错: {}", addressPort, e.getMessage());
                        return null;
                    });
            })
            .collect(Collectors.toList());

        return CompletableFuture.allOf(futures.toArray(new CompletableFuture[0]));
    }
}
