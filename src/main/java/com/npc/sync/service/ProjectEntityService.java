package com.npc.sync.service;

import com.npc.sync.entity.ProjectEntity;

public interface ProjectEntityService {
    ProjectEntity getProjectEntityByProjectId(String projectId);

    void updateProjectEntity(ProjectEntity projectEntity);

    void updateProjectEntityLastUpdateTime(String projectId);

    void insertProjectEntity(ProjectEntity projectEntity);

    String getIndexFileByProjectId(String projectId);

    void updateProjectEntityStatus(String projectId, ProjectEntity.StatusEnum status);
}
