package com.npc.sync.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.npc.sync.entity.SyncEntity;
import com.npc.sync.mapper.SyncMapper;
import com.npc.sync.service.SyncEntityService;

@Service
public class SyncEntityServiceImpl implements SyncEntityService{
    private static final Logger log = LoggerFactory.getLogger(SyncEntityServiceImpl.class);

    @Autowired
    private SyncMapper syncMapper;

    @Override
    public void insertSyncEntity(SyncEntity syncEntity) {
        int insertedRows = syncMapper.insert(syncEntity);

        if (insertedRows == 0) {
            log.warn("未找到projectId为{}的记录，插入失败", syncEntity.getProjectId());
        }
    }

    @Override
    public List<SyncEntity> getSyncEntitiesByUserId(String userId) {
        QueryWrapper<SyncEntity> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("user_id", userId);
        return syncMapper.selectList(queryWrapper);
    }

    @Override
    public void deleteSyncEntityByProjectId(String projectId) {
        QueryWrapper<SyncEntity> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("project_id", projectId);
        int deletedRows = syncMapper.delete(queryWrapper);
        if (deletedRows == 0) {
            log.warn("未找到projectId为{}的记录，删除失败", projectId);
        }
    }

    @Override
    public SyncEntity getSyncEntityByProjectId(String projectId) {
        SyncEntity syncEntity = null;
        QueryWrapper<SyncEntity> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("project_id", projectId);
        queryWrapper.last("LIMIT 1");
        syncEntity = syncMapper.selectOne(queryWrapper);
        return syncEntity;
    }

    @Override   
    public void updateSyncEntity(SyncEntity syncEntity) {
        QueryWrapper<SyncEntity> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("project_id", syncEntity.getProjectId());
        int updatedRows = syncMapper.update(syncEntity, queryWrapper);
        if (updatedRows == 0) {
            log.warn("未找到projectId为{}的记录，更新失败", syncEntity.getProjectId());
        }
    }
}
