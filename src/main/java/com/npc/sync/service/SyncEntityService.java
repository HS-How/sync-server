package com.npc.sync.service;

import java.util.List;

import com.npc.sync.entity.SyncEntity;

public interface SyncEntityService {
    void insertSyncEntity(SyncEntity syncEntity);
    List<SyncEntity> getSyncEntitiesByUserId(String userId);
    void deleteSyncEntityByProjectId(String projectId);
    SyncEntity getSyncEntityByProjectId(String projectId);
    void updateSyncEntity(SyncEntity syncEntity);
}
