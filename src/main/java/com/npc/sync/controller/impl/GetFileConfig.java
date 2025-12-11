package com.npc.sync.controller.impl;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.OffsetDateTime;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.DigestUtils;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.npc.sync.controller.Endpoint;
import com.npc.sync.entity.ProjectEntity;
import com.npc.sync.entity.SyncEntity;
import com.npc.sync.service.ProjectEntityService;
import com.npc.sync.service.SyncEntityService;
import com.npc.sync.util.RecordServiceUtil;
import com.npc.sync.util.FileUtil;
import com.npc.sync.util.PathUtil;

import io.netty.handler.codec.http.FullHttpRequest;
import io.netty.handler.codec.http.HttpMethod;
import io.netty.util.CharsetUtil;

@Component
public class GetFileConfig implements Endpoint {

    private static final Logger log = LoggerFactory.getLogger(GetFileConfig.class);

    @Autowired
    private ProjectEntityService projectService;

    @Autowired
    private SyncEntityService syncEntityService;

    @Override
    public Object handle(FullHttpRequest fullHttpRequest) throws Exception {
        JSONObject jsonObject = JSON.parseObject(fullHttpRequest.content().toString(CharsetUtil.UTF_8));

        String enterpriseId = jsonObject.getString("enterpriseId");
        String projectName = jsonObject.getString("projectName");
        String userId = jsonObject.getString("userId");
        String projectId = jsonObject.getString("projectId");

        log.info("获取文件配置: projectName={}, userId={}, projectId={}", projectName, userId, projectId);

        ProjectEntity projectEntity = projectService.getProjectEntityByProjectId(projectId);

        if (isNewProject(projectEntity)) {
            return handleNewProject(enterpriseId, projectId, projectName, userId);
        } else {
            return handleExistingProject(projectEntity);
        }
    }

    private boolean isNewProject(ProjectEntity projectEntity) {
        return projectEntity == null || 
               projectEntity.getIndex() == null || 
               projectEntity.getIndex().isEmpty() ||
               ProjectEntity.StatusEnum.DELETED.equals(projectEntity.getStatus());
    }

    private Object handleNewProject(String enterpriseId, String projectId, String projectName, String userId) {
        log.info("未查到表中有{}的有效项目记录,准备创建或更新记录...", projectId);

        upsertProjectEntity(projectId, projectName, userId);
        upsertSyncEntity(enterpriseId, userId, projectId, projectName);

        JSONObject response = new JSONObject();
        response.put("result", false);
        response.put("message", "未找到文件配置");
        return response.toString();
    }

    private void upsertProjectEntity(String projectId, String projectName, String userId) {
        String index = DigestUtils.md5DigestAsHex((userId + projectId + projectName).getBytes(StandardCharsets.UTF_8));

        ProjectEntity projectEntity = projectService.getProjectEntityByProjectId(projectId);
        if (projectEntity == null) {
            projectEntity = new ProjectEntity();
        }

        projectEntity.setProjectId(projectId);
        projectEntity.setIndex(index);
        projectEntity.setLastUpdateTime(OffsetDateTime.now());
        projectEntity.setRootPath(Paths.get(PathUtil.getBaseProjectDir(), userId, projectId, projectName).toString());
        projectEntity.setStatus(ProjectEntity.StatusEnum.INITIALIZED);

        if (projectEntity.getCreateTime() == null) {
            projectEntity.setCreateTime(OffsetDateTime.now());
            projectService.insertProjectEntity(projectEntity);
        } else {
            projectService.updateProjectEntity(projectEntity);
        }
    }

    private void upsertSyncEntity(String enterpriseId, String userId, String projectId, String projectName) {
        SyncEntity syncEntity = syncEntityService.getSyncEntityByProjectId(projectId);
        if (syncEntity == null) {
            syncEntity = new SyncEntity();
        }

        syncEntity.setEnterpriseId(enterpriseId);
        syncEntity.setUserId(userId);
        syncEntity.setProjectId(projectId);
        syncEntity.setProjectName(projectName);
        if (projectId.contains("briefcase")) {
            syncEntity.setProjectType(SyncEntity.ProjectTypeEnum.SHUSHAN);
        } else {
            syncEntity.setProjectType(SyncEntity.ProjectTypeEnum.NORMAL);
        }

        if (syncEntity.getId() == null) {
            syncEntityService.insertSyncEntity(syncEntity);
        } else {
            syncEntityService.updateSyncEntity(syncEntity);
        }
    }

    private Object handleExistingProject(ProjectEntity projectEntity) throws Exception {
        log.info("找到projectId为{}的记录, 读取index文件{}", projectEntity.getProjectId(), projectEntity.getIndex());
        
        Path indexPath = Paths.get(PathUtil.getIndexFileDir(), projectEntity.getIndex() + ".json");
        if (!Files.exists(indexPath)) {
            return handleMissingIndexFile(projectEntity.getProjectId());
        }

        JSONObject jsonContent = readAndUpdateIndexFile(indexPath, projectEntity.getIndex());
        return createSuccessResponse(projectEntity, jsonContent);
    }

    private Object handleMissingIndexFile(String projectId) {
        log.error("没有找到projectId为{}的json文件或操作记录文件,将按照新项目处理", projectId);
        JSONObject response = new JSONObject();
        response.put("result", false);
        response.put("message", "未找到文件配置");
        return response.toString();
    }

    private JSONObject readAndUpdateIndexFile(Path indexPath, String index) throws Exception {
        String fileContent = new String(Files.readAllBytes(indexPath), StandardCharsets.UTF_8);
        JSONObject jsonContent = fileContent.isEmpty() ? new JSONObject() : JSON.parseObject(fileContent);

        String recordFileName = index + ".record";
        List<JSONObject> records = RecordServiceUtil.readAllRecords(recordFileName);
        if (records != null && !records.isEmpty()) {
            for (JSONObject record : records) {
                String operationType = record.getString("operationType");
                String filePath = record.getString("filePath");
                if ("add".equals(operationType)) {
                    if (!jsonContent.containsKey(filePath)) {
                        jsonContent.put(filePath, 1L);
                    }
                } else if ("delete".equals(operationType)) {
                    jsonContent.remove(filePath);
                }
            }
        } else {
            log.info("记录文件为空或不存在,无需更新jsonContent");
        }

        FileUtil.writeFile(indexPath, JSON.toJSONString(jsonContent).getBytes(StandardCharsets.UTF_8));
        RecordServiceUtil.clearAllRecords(recordFileName);

        return jsonContent;
    }

    private Object createSuccessResponse(ProjectEntity projectEntity, JSONObject jsonContent) {
        JSONObject response = new JSONObject();
        response.put("result", true);
        response.put("message", "文件配置获取成功");
        response.put("lastUpdateTime", projectEntity.getLastUpdateTime().toEpochSecond());
        response.put("data", jsonContent);
        return response.toString();
    }

    @Override
    public String getEndpoint() {
        return "getfileconfig";
    }

    @Override
    public HttpMethod getSupportedMethod() {
        return HttpMethod.POST;
    }
}