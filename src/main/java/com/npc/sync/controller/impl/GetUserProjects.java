package com.npc.sync.controller.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.npc.sync.controller.Endpoint;
import com.npc.sync.entity.ProjectEntity;
import com.npc.sync.entity.SyncEntity;
import com.npc.sync.entity.SyncEntity.ProjectTypeEnum;
import com.npc.sync.service.SyncEntityService;
import com.npc.sync.service.ProjectEntityService;
import io.netty.handler.codec.http.FullHttpRequest;
import io.netty.handler.codec.http.HttpMethod;
import io.netty.util.CharsetUtil;

@Component
public class GetUserProjects implements Endpoint {

    @Autowired
    private SyncEntityService syncEntityService;

    @Autowired
    private ProjectEntityService projectEntityService;

    @Override
    public Object handle(FullHttpRequest fullHttpRequest) throws Exception {
        String content = fullHttpRequest.content().toString(CharsetUtil.UTF_8);
        JSONObject jsonObject = JSON.parseObject(content);

        String userId = jsonObject.getString("userId");

        // 获取该用户的所有项目（projectId）
        List<SyncEntity> syncEntities = syncEntityService.getSyncEntitiesByUserId(userId);
        ProjectEntity projectEntity;

        // 创建一个JSON数组来存储所有项目信息
        JSONArray projectInfoArray = new JSONArray();

        // 获取每个项目的信息：projectId, projectName, createTime, lastModifiedTime
        for (SyncEntity entity : syncEntities) {
            String projectId = entity.getProjectId();
            projectEntity = projectEntityService.getProjectEntityByProjectId(projectId);
            ProjectTypeEnum projectType = entity.getProjectType();

            JSONObject projectInfo = new JSONObject();
            projectInfo.put("projectId", projectId);
            projectInfo.put("projectName", entity.getProjectName());
            projectInfo.put("createTime", projectEntity.getCreateTime());
            projectInfo.put("lastModifiedTime", projectEntity.getLastUpdateTime());
            projectInfo.put("projectType", projectType.getValue());

            projectInfoArray.add(projectInfo);
        }

        // 直接返回JSON数组
        return projectInfoArray.toJSONString();
    }

    @Override
    public String getEndpoint() {
        return "getuserprojects";
    }

    @Override
    public HttpMethod getSupportedMethod() {
        return HttpMethod.POST;
    }

}
