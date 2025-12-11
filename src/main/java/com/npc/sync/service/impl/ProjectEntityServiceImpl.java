package com.npc.sync.service.impl;

import java.time.OffsetDateTime;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.npc.sync.entity.ProjectEntity;
import com.npc.sync.entity.ProjectEntity.StatusEnum;
import com.npc.sync.mapper.ProjectMapper;
import com.npc.sync.service.ProjectEntityService;
import com.npc.sync.util.RedisUtil;

@Service
public class ProjectEntityServiceImpl implements ProjectEntityService {
    private static final Logger log = LoggerFactory.getLogger(ProjectEntityServiceImpl.class);

    @Autowired
    private RedisUtil redisUtil;
    @Autowired
    private ProjectMapper projectMapper;
    
    @Value("${sync.config.redis-expire-time}")
    private long REDIS_EXPIRE_TIME;

    @Override
    public ProjectEntity getProjectEntityByProjectId(String projectId) {
        ProjectEntity projectEntity = getProjectEntityFromRedis(projectId);
        if (projectEntity != null) {
            return projectEntity;
        }

        QueryWrapper<ProjectEntity> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("project_id", projectId).last("LIMIT 1");
        projectEntity = projectMapper.selectOne(queryWrapper);

        if (projectEntity != null) {
            setProjectEntityToRedis(projectEntity);
        }

        return projectEntity;
    }

    /*
     * 专门负责将数据更新到Postgresql数据库
     */
    @Override
    public void updateProjectEntity(ProjectEntity projectEntity) {
        QueryWrapper<ProjectEntity> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("project_id", projectEntity.getProjectId());

        int updatedRows = projectMapper.update(projectEntity, queryWrapper);

        if (updatedRows == 0) {
        log.warn("未找到projectId为{}的记录，更新失败", projectEntity.getProjectId());
        } else {
        log.info("成功更新projectId为{}的记录", projectEntity.getProjectId());
        }
    }

    @Override
    public void updateProjectEntityLastUpdateTime(String projectId) {
        ProjectEntity projectEntity = getProjectEntityByProjectId(projectId);
        if (projectEntity != null) {
            projectEntity.setLastUpdateTime(OffsetDateTime.now());
            setProjectEntityToRedis(projectEntity);
        }
    }

    @Override
    public void insertProjectEntity(ProjectEntity projectEntity) {
        int insertedRows = projectMapper.insert(projectEntity);

        if (insertedRows == 0) {
            log.warn("未找到projectId为{}的记录，插入失败", projectEntity.getProjectId());
        } else {
            log.info("成功插入projectId为{}的记录", projectEntity.getProjectId());
            setProjectEntityToRedis(projectEntity);
        }
    }

    @Override
    public String getIndexFileByProjectId(String projectId) {
        try {
            ProjectEntity projectEntity = getProjectEntityFromRedis(projectId);
            if (projectEntity != null && projectEntity.getIndex() != null) {
                log.debug("从Redis获取到projectId为{}的索引文件", projectId);
                return projectEntity.getIndex();
            }

            projectEntity = getProjectEntityByProjectId(projectId);
            if (projectEntity != null) {
                setProjectEntityToRedis(projectEntity);
                log.info("已将projectId为{}的数据更新到Redis", projectId);
                return projectEntity.getIndex();
            } else {
                log.warn("未找到projectId为{}的记录", projectId);
                return null;
            }
        } catch (Exception e) {
            log.error("获取projectId为{}的索引时发生错误", projectId, e);
            return null;
        }
    }

    @Override
    public void updateProjectEntityStatus(String projectId, StatusEnum status) {
        ProjectEntity projectEntity = getProjectEntityByProjectId(projectId);
        if (projectEntity != null) {
            projectEntity.setStatus(status);
            setProjectEntityToRedis(projectEntity);
        }
    }

    private ProjectEntity getProjectEntityFromRedis(String projectId) {
        Object redisData = redisUtil.get("project:" + projectId + ":entity");
        if (redisData instanceof JSONObject) {
            return ((JSONObject) redisData).toJavaObject(ProjectEntity.class);
        }
        return null;
    }

    private void setProjectEntityToRedis(ProjectEntity projectEntity) {
        redisUtil.set("project:" + projectEntity.getProjectId() + ":entity", projectEntity, REDIS_EXPIRE_TIME);
    }
}