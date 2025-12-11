package com.npc.sync.controller.impl;

import java.nio.file.Path;
import java.nio.file.Paths;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.npc.sync.entity.ProjectEntity;
import com.npc.sync.notification.NotificationService;
import com.npc.sync.service.ProjectEntityService;
import com.npc.sync.service.SyncEntityService;
import com.npc.sync.controller.Endpoint;
import com.npc.sync.entity.NotificationEntity;
import com.npc.sync.util.RedisUtil;
import com.npc.sync.util.FileUtil;
import com.npc.sync.util.PathUtil;

import io.netty.handler.codec.http.FullHttpRequest;
import io.netty.handler.codec.http.HttpMethod;
import io.netty.util.CharsetUtil;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class RemoveProjects implements Endpoint {

    private final Logger log = LoggerFactory.getLogger(RemoveProjects.class);

    @Autowired
    private ProjectEntityService projectService;

    @Autowired
    private SyncEntityService syncEntityService;
    
    @Autowired
    private NotificationService notificationService;

    @Autowired
    private RedisUtil redisUtil;

    @Override
    public Object handle(FullHttpRequest fullHttpRequest) throws Exception {
        String userId = fullHttpRequest.headers().get("userId");

        // 解析JSON格式的消息体
        String content = fullHttpRequest.content().toString(CharsetUtil.UTF_8);
        JSONObject jsonObject = JSON.parseObject(content);
        JSONArray projectIdsArray = jsonObject.getJSONArray("projectIds");

        List<String> projectIds = projectIdsArray.toJavaList(String.class);
        
        return projectIds.parallelStream()
                .map(projectId -> removeProject(userId, projectId))
                .collect(Collectors.toList())
                .toString();
    }

    private JSONObject removeProject(String userId, String projectId) {
        JSONObject result = new JSONObject();
        result.put("projectId", projectId);

        try {
            ProjectEntity projectEntity = projectService.getProjectEntityByProjectId(projectId);
            if (projectEntity == null) {
                return createErrorResult(result, String.format("项目 %s 不存在", projectId));
            }

            if (projectEntity.getStatus() != ProjectEntity.StatusEnum.FULL) {
                log.warn("非全量上传项目, 无法删除: {}", projectId);
                return createErrorResult(result, String.format("非全量上传项目 %s 无法删除", projectId));
            }

            String rootPath = projectEntity.getRootPath();
            Path projectPath = Paths.get(rootPath).getParent();
            Path indexPath = Paths.get(PathUtil.getIndexFileDir(), projectEntity.getIndex() + ".json");
            Path recordPath = Paths.get(PathUtil.getIndexFileDir(), projectEntity.getIndex() + ".record");

            FileUtil.deleteDirectory(projectPath);
            FileUtil.deleteFile(indexPath);
            FileUtil.deleteFile(recordPath);
            projectEntity.setStatus(ProjectEntity.StatusEnum.DELETED);
            projectService.updateProjectEntity(projectEntity);

            syncEntityService.deleteSyncEntityByProjectId(projectId);

            Set<String> keys = redisUtil.keys("project:" + projectId + "*");
            for (String key : keys) {
                redisUtil.del(key);
            }

            notificationService.sendNotificationAsync(userId, projectId, rootPath, rootPath,
                    NotificationEntity.NotificationTypeEnum.REMOVE, "v1.0", null, null);

            result.put("result", true);
            result.put("message", String.format("项目 %s 删除成功", projectId));
            log.info("项目删除成功: {}", projectId);
        } catch (Exception e) {
            log.error("删除项目失败: {}", projectId, e);
            return createErrorResult(result, String.format("删除项目 %s 失败", projectId));
        }

        return result;
    }

    private JSONObject createErrorResult(JSONObject result, String message) {
        result.put("result", false);
        result.put("message", message);
        return result;
    }

    @Override
    public String getEndpoint() {
        return "removeprojects";
    }

    @Override
    public HttpMethod getSupportedMethod() {
        return HttpMethod.POST;
    }

}
