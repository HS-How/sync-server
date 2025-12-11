package com.npc.sync.controller.impl;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.npc.sync.controller.Endpoint;
import com.npc.sync.entity.NotificationEntity;
import com.npc.sync.entity.ProjectEntity;
import com.npc.sync.notification.NotificationService;
import com.npc.sync.service.ProjectEntityService;
import com.npc.sync.util.RecordServiceUtil;
import com.npc.sync.util.RedisUtil;
import com.npc.sync.util.FileUtil;
import com.npc.sync.util.PathUtil;
import com.alibaba.fastjson2.JSONObject;
import io.netty.handler.codec.http.FullHttpRequest;
import io.netty.handler.codec.http.HttpMethod;

@Component
public class UploadFile implements Endpoint {

    private static final Logger log = LoggerFactory.getLogger(UploadFile.class);

    @Autowired
    private ProjectEntityService projectService;
    @Autowired
    private NotificationService notificationService;
    @Autowired
    private RedisUtil redisUtil;

    @Override
    public Object handle(FullHttpRequest fullHttpRequest) throws Exception {
        String projectName = fullHttpRequest.headers().get("projectName");
        String userId = fullHttpRequest.headers().get("userId");
        String projectId = fullHttpRequest.headers().get("projectId");
        String filePath = URLDecoder.decode(fullHttpRequest.headers().get("filePath"),
                StandardCharsets.UTF_8);
        String groupId = fullHttpRequest.headers().contains("groupId") ? fullHttpRequest.headers().get("groupId")
                : null;
        String timestamp = fullHttpRequest.headers().contains("timestamp") ? fullHttpRequest.headers().get("timestamp")
                : null;

        String operationType = fullHttpRequest.headers().get("operationType");
        if ("1".equals(operationType)) {
            operationType = "add";
        } else if ("2".equals(operationType)) {
            operationType = "change";
        }

        log.info("上传文件: filePath:{}", filePath);

        // 单独处理客户端发来的.tor/sync_index.json文件, 将其存放至特定目录
        if (filePath.endsWith(".tor/sync_index.json") || filePath.endsWith(".tor\\sync_index.json")) {
            log.info("该文件为index文件, 开始处理");
            return handleIndexFile(fullHttpRequest);
        }

        String serverFilePath = PathUtil.getServerPath(projectName, userId, projectId, filePath);

        log.info("projectName:{}, userId:{}, projectId:{}, filePath:{}, serverFilePath:{}", projectName, userId,
                projectId,
                filePath, serverFilePath);

        /*
         * 1. 写入文件内容
         * 2. 更新数据库中project表中的lastUpdateTime属性
         * 3. 更新操作记录
         * 4. 发送通知
         */

        Files.createDirectories(Paths.get(serverFilePath).getParent());
        byte[] bytes = FileUtil.getFileContent(fullHttpRequest);
        FileUtil.writeFile(Paths.get(serverFilePath), bytes);

        // 更新数据库中project表中的lastUpdateTime属性
        projectService.updateProjectEntityLastUpdateTime(projectId);

        // 查询Redis该项目是否已完成全量上传，如果已完成，则发送通知
        String fullUploadSuccess = (String) redisUtil.get("project:" + projectId + ":fullUploadSuccess");
        if (fullUploadSuccess != null && "true".equals(fullUploadSuccess)) {
            String rootPath = projectService.getProjectEntityByProjectId(projectId).getRootPath();
            // 更新操作记录
            String recordFilePath = projectService.getProjectEntityByProjectId(projectId).getIndex() + ".record";
            RecordServiceUtil.recordModified(recordFilePath, operationType, filePath);
            // 发送通知
            NotificationEntity.NotificationTypeEnum operation = "add".equals(operationType)
                    ? NotificationEntity.NotificationTypeEnum.CREATE
                    : NotificationEntity.NotificationTypeEnum.UPDATE;
            notificationService.sendNotificationAsync(userId, projectId, rootPath, filePath, operation, "v1.0", groupId,
                    timestamp);
        } else {
            // 说明该项目还未完成全量上传
            projectService.updateProjectEntityStatus(projectId, ProjectEntity.StatusEnum.UPLOADING);
        }

        JSONObject response = new JSONObject();
        response.put("result", true);
        response.put("message", "文件 '" + serverFilePath + "' 上传成功");

        return response.toString();
    }

    private Object handleIndexFile(FullHttpRequest fullHttpRequest) throws Exception {
        String projectName = fullHttpRequest.headers().get("projectName");
        String userId = fullHttpRequest.headers().get("userId");
        String projectId = fullHttpRequest.headers().get("projectId");
        String groupId = fullHttpRequest.headers().contains("groupId") ? fullHttpRequest.headers().get("groupId")
                : null;
        String timestamp = fullHttpRequest.headers().contains("timestamp") ? fullHttpRequest.headers().get("timestamp")
                : null;
        ProjectEntity projectEntity = projectService.getProjectEntityByProjectId(projectId);
        if (projectEntity == null) {
            throw new IllegalArgumentException("未找到projectId为" + projectId + "的记录");
        }

        String index = projectEntity.getIndex() + ".json";

        Path baseDir = Paths.get(PathUtil.getIndexFileDir()).toAbsolutePath().normalize();
        Path indexPath = baseDir.resolve(index);

        // 检查indexPath是否在baseDir内
        if (!indexPath.startsWith(baseDir)) {
            throw new SecurityException("非法的文件路径");
        }

        // 写入文件
        Files.createDirectories(indexPath.getParent());
        byte[] bytes = FileUtil.getFileContent(fullHttpRequest);
        FileUtil.writeFile(indexPath, bytes);

        // 将"项目全量上传成功"的信息写入到Redis,并设置永不过期
        redisUtil.set("project:" + projectId + ":fullUploadSuccess", "true", -1);
        projectService.updateProjectEntityStatus(projectId, ProjectEntity.StatusEnum.FULL);

        // 发送通知
        String rootPath = projectService.getProjectEntityByProjectId(projectId).getRootPath();
        notificationService.sendNotificationAsync(userId, projectId, rootPath, projectName,
                NotificationEntity.NotificationTypeEnum.FULL, "v1.0", groupId, timestamp);

        // TODO：修改npc_file数据表

        JSONObject response = new JSONObject();
        response.put("result", true);
        response.put("message", "index文件上传成功");

        return response.toString();
    }

    @Override
    public String getEndpoint() {
        return "uploadfile";
    }

    @Override
    public HttpMethod getSupportedMethod() {
        return HttpMethod.POST;
    }

}
