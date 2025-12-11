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

import com.alibaba.fastjson2.JSONArray;

import com.alibaba.fastjson2.JSONObject;
import com.npc.sync.service.ProjectEntityService;
import com.npc.sync.controller.Endpoint;
import com.npc.sync.entity.NotificationEntity;
import com.npc.sync.notification.NotificationService;
import com.npc.sync.util.RecordServiceUtil;
import com.npc.sync.util.RedisUtil;
import com.npc.sync.util.PathUtil;

import io.netty.handler.codec.http.FullHttpRequest;
import io.netty.handler.codec.http.HttpMethod;
import io.netty.util.CharsetUtil;

import com.alibaba.fastjson2.JSON;

@Component
public class DeleteFile implements Endpoint {

    private final Logger log = LoggerFactory.getLogger(DeleteFile.class);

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

        // 解析JSON格式的消息体
        String content = fullHttpRequest.content().toString(CharsetUtil.UTF_8);
        JSONObject jsonObject = JSON.parseObject(content);
        JSONArray filePathsArray = jsonObject.getJSONArray("paths");

        String operationType = "delete";
        JSONArray resultArray = new JSONArray();

        // 查询Redis该项目是否已完成全量上传，需要考虑没有该键的情况
        String fullUploadSuccess = (String) redisUtil.get("project:" + projectId + ":fullUploadSuccess");
        String rootPath = projectService.getProjectEntityByProjectId(projectId).getRootPath();

        for (int i = 0; i < filePathsArray.size(); i++) {
            String filePath = URLDecoder.decode(filePathsArray.getString(i), StandardCharsets.UTF_8);
            log.info("参数列表：projectName={}, userId={}, projectId={}, filePath={}", projectName, userId,
                    projectId, filePath);

            String serverFilePath = PathUtil.getServerPath(projectName, userId, projectId, filePath);
            Path path = Paths.get(serverFilePath);

            JSONObject fileResult = new JSONObject();

            if (Files.isDirectory(path)) {
                fileResult.put("result", false);
                fileResult.put("message", String.format("'%s' 是目录，无法删除。请使用删除目录功能", filePath));
                resultArray.add(fileResult);
                continue;
            }

            if (!Files.exists(path)) {
                fileResult.put("result", false);
                fileResult.put("message", String.format("文件 '%s' 不存在，无法删除", filePath));
                resultArray.add(fileResult);
                continue;
            }

            try {
                Files.delete(path);
                fileResult.put("result", true);
                fileResult.put("message", String.format("文件 '%s' 删除成功", filePath));

                if (fullUploadSuccess != null && "true".equals(fullUploadSuccess)) {
                    // 更新修改记录文件
                    String recordFilePath = projectService.getProjectEntityByProjectId(projectId).getIndex()
                            + ".record";
                    RecordServiceUtil.recordModified(recordFilePath, operationType, filePath);
                    // 发送通知
                    notificationService.sendNotificationAsync(userId, projectId, rootPath, filePath,
                            NotificationEntity.NotificationTypeEnum.DELETE,
                            "v1.0", null, null);
                }
            } catch (Exception e) {
                fileResult.put("result", false);
                fileResult.put("message", String.format("文件 '%s' 删除失败：%s", filePath, e.getMessage()));
            }

            resultArray.add(fileResult);
        }

        // 更新数据库中project表中的lastUpdateTime属性
        projectService.updateProjectEntityLastUpdateTime(projectId);

        return resultArray.toString();
    }

    @Override
    public String getEndpoint() {
        return "deletefile";
    }

    @Override
    public HttpMethod getSupportedMethod() {
        return HttpMethod.POST;
    }
}
