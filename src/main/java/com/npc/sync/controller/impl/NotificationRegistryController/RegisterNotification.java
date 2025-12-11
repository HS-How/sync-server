package com.npc.sync.controller.impl.NotificationRegistryController;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Collectors;
import java.util.Arrays;
import java.util.ArrayList;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.DigestUtils;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.npc.sync.controller.Endpoint;
import com.npc.sync.entity.NotificationEntity;
import com.npc.sync.service.NotificationEntityService;
import io.netty.handler.codec.http.FullHttpRequest;
import io.netty.handler.codec.http.HttpMethod;
import io.netty.util.CharsetUtil;
import com.npc.sync.util.NotificationTypeParser;

@Component
public class RegisterNotification implements Endpoint {

    private static final Logger log = LoggerFactory.getLogger(RegisterNotification.class);

    @Autowired
    private NotificationEntityService notificationEntityService;

    @Override
    public Object handle(FullHttpRequest fullHttpRequest) throws Exception {
        JSONObject jsonObject = JSON.parseObject(fullHttpRequest.content().toString(CharsetUtil.UTF_8));
        Boolean https = jsonObject.getBoolean("https") != null ? jsonObject.getBoolean("https") : false;
        String address = jsonObject.getString("address");
        int port = jsonObject.getIntValue("port");
        
        List<NotificationEntity.NotificationTypeEnum> types;
        if (jsonObject.containsKey("types") && !jsonObject.getJSONArray("types").isEmpty()) {
            JSONArray typesArray = jsonObject.getJSONArray("types");
            types = typesArray.stream()
                    .map(NotificationTypeParser::parseNotificationType)
                    .distinct()
                    .collect(Collectors.toList());
        } else {
            types = Arrays.asList(NotificationEntity.NotificationTypeEnum.values());
        }

        String uniqueId = DigestUtils.md5DigestAsHex((https + ":" + address + ":" + port).getBytes(StandardCharsets.UTF_8));
        // 将原先的数据设为已删除
        notificationEntityService.deleteNotificationEntity(uniqueId, null);

        List<NotificationEntity> notificationEntities = new ArrayList<>();
        for (NotificationEntity.NotificationTypeEnum type : types) {
            NotificationEntity notificationEntity = new NotificationEntity();
            notificationEntity.setUniqueId(uniqueId);
            notificationEntity.setHttps(https);
            notificationEntity.setAddress(address);
            notificationEntity.setPort(port);
            notificationEntity.setNotificationType(type);
            notificationEntity.setNotificationStatus(NotificationEntity.NotificationStatusEnum.REGISTERED);
            notificationEntities.add(notificationEntity);
        }

        // 批量插入通知实体
        notificationEntityService.insertNotificationEntities(notificationEntities);

        log.info("注册成功，注册地址为 " + address + ":" + port + "，注册类型为 " + types);

        // 创建返回结果
        JSONObject result = new JSONObject();
        result.put("result", true);
        result.put("message", "注册成功");

        return result.toString();
    }

    @Override
    public String getEndpoint() {
        return "v1/register";
    }

    @Override
    public HttpMethod getSupportedMethod() {
        return HttpMethod.POST;
    }

}
