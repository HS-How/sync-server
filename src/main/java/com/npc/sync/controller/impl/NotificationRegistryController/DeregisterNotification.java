package com.npc.sync.controller.impl.NotificationRegistryController;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.DigestUtils;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.npc.sync.controller.Endpoint;
import com.npc.sync.entity.NotificationEntity;
import com.npc.sync.service.NotificationEntityService;
import io.netty.handler.codec.http.FullHttpRequest;
import io.netty.handler.codec.http.HttpMethod;
import io.netty.util.CharsetUtil;
import com.npc.sync.util.NotificationTypeParser;

@Component
public class DeregisterNotification implements Endpoint {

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
            types = jsonObject.getJSONArray("types").stream()
                    .map(NotificationTypeParser::parseNotificationType)
                    .distinct()
                    .collect(Collectors.toList());
        } else {
            types = null;
        }

        String uniqueId = DigestUtils
                .md5DigestAsHex((https + ":" + address + ":" + port).getBytes(StandardCharsets.UTF_8));
        notificationEntityService.deleteNotificationEntity(uniqueId, types);

        JSONObject result = new JSONObject();
        result.put("result", true);
        result.put("message", "取消注册成功");

        return result.toString();
    }

    @Override
    public String getEndpoint() {
        return "v1/deregister";
    }

    @Override
    public HttpMethod getSupportedMethod() {
        return HttpMethod.POST;
    }

}
