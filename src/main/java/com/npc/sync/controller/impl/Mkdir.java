package com.npc.sync.controller.impl;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.npc.sync.service.ProjectEntityService;
import com.npc.sync.controller.Endpoint;
import com.npc.sync.entity.NotificationEntity;
import com.npc.sync.notification.NotificationService;
import com.npc.sync.util.RedisUtil;
import com.npc.sync.util.PathUtil;

import io.netty.handler.codec.http.FullHttpRequest;
import io.netty.handler.codec.http.HttpMethod;
import io.netty.util.CharsetUtil;

@Component
public class Mkdir implements Endpoint {

    private static final Logger log = LoggerFactory.getLogger(Mkdir.class);

    @Autowired
    private ProjectEntityService projectService;
    @Autowired
    private NotificationService notificationService;
    @Autowired
    private RedisUtil redisUtil;

    @Override
    public Object handle(FullHttpRequest fullHttpRequest) throws Exception {
        String content = fullHttpRequest.content().toString(CharsetUtil.UTF_8);
        JSONObject jsonObject = JSON.parseObject(content);

        String projectName = jsonObject.getString("projectName");
        String userId = jsonObject.getString("userId");
        String projectId = jsonObject.getString("projectId");
        String directoryPath = URLDecoder.decode(jsonObject.getString("directoryPath"),
                StandardCharsets.UTF_8);

        log.info("projectName: {}, userId: {}, projectId: {}, directoryPath: {}", projectName, userId, projectId,
                directoryPath);

        String serverDirPath = PathUtil.getServerPath(projectName, userId, projectId, directoryPath);

        log.info("创建服务器目录: {}", serverDirPath);

        Path path = Paths.get(serverDirPath);
        Files.createDirectories(path);

        // 更新数据库中project表中的lastUpdateTime属性
        projectService.updateProjectEntityLastUpdateTime(projectId);

        // 发送通知
        String fullUploadSuccess = (String) redisUtil.get("project:" + projectId + ":fullUploadSuccess");
        String rootPath = projectService.getProjectEntityByProjectId(projectId).getRootPath();
        if (fullUploadSuccess != null && "true".equals(fullUploadSuccess)) {
            notificationService.sendNotificationAsync(userId, projectId, rootPath, directoryPath,
                    NotificationEntity.NotificationTypeEnum.CREATE, "v1.0", null, null);
        }

        // 创建JSON响应对象
        JSONObject response = new JSONObject();
        response.put("result", true);
        response.put("message", "目录 '" + path.getFileName() + "' 创建成功");

        // 返回JSON字符串
        return response.toJSONString();
    }

    @Override
    public String getEndpoint() {
        return "mkdir";
    }

    @Override
    public HttpMethod getSupportedMethod() {
        return HttpMethod.POST;
    }

}
