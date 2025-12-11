package com.npc.sync.controller.impl;

import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;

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
public class DeleteDir implements Endpoint {
    private static final Logger log = LoggerFactory.getLogger(DeleteDir.class);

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

        log.info("删除目录: projectName={}, userId={}, projectId={}, directoryPath={}",
                projectName, userId, projectId, directoryPath);

        String serverDirPath = PathUtil.getServerPath(projectName, userId, projectId, directoryPath);

        log.info("准备删除服务器目录: {}", serverDirPath);

        Files.walkFileTree(Paths.get(serverDirPath), new SimpleFileVisitor<Path>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                Files.delete(file);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult postVisitDirectory(Path dir, IOException exc) throws IOException {
                Files.delete(dir);
                return FileVisitResult.CONTINUE;
            }
        });

        // 更新数据库中project表中的lastUpdateTime属性
        projectService.updateProjectEntityLastUpdateTime(projectId);

        // 发送通知
        String fullUploadSuccess = (String) redisUtil.get("project:" + projectId + ":fullUploadSuccess");
        if (fullUploadSuccess != null && "true".equals(fullUploadSuccess)) {
            String rootPath = projectService.getProjectEntityByProjectId(projectId).getRootPath();
            notificationService.sendNotificationAsync(userId, projectId, rootPath, directoryPath,
                    NotificationEntity.NotificationTypeEnum.DELETE, "v1.0", null, null);
        }

        // 使用fastjson2创建响应JSON对象
        JSONObject response = new JSONObject();
        response.put("result", true);
        response.put("message", "目录 '" + serverDirPath + "' 删除成功");

        // 返回JSON字符串
        return JSON.toJSONString(response);
    }

    @Override
    public String getEndpoint() {
        return "deletedir";
    }

    @Override
    public HttpMethod getSupportedMethod() {
        return HttpMethod.POST;
    }
}
