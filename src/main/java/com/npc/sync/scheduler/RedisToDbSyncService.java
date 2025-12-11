package com.npc.sync.scheduler;

import com.alibaba.fastjson2.JSONObject;
import com.npc.sync.entity.ProjectEntity;
import com.npc.sync.service.ProjectEntityService;
import com.npc.sync.util.RedisUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.Set;

@Service
public class RedisToDbSyncService {

    private static final Logger log = LoggerFactory.getLogger(RedisToDbSyncService.class);

    @Autowired
    private RedisUtil redisUtil;
    @Autowired
    private ProjectEntityService projectService;

    @Scheduled(fixedRate = 5 * 60 * 1000) // 每5分钟执行一次
    public void syncRedisToDb() {
        log.info("开始同步Redis数据到数据库");

        Set<String> keys = redisUtil.keys("project:*:entity");
        if (keys.isEmpty()) {
            log.info("未找到需要同步的Redis数据");
            return;
        }

        for (String key : keys) {
            try {
                Object redisData = redisUtil.get(key);
                if (redisData instanceof JSONObject) {
                    JSONObject jsonObject = (JSONObject) redisData;
                    ProjectEntity projectEntity = jsonObject.toJavaObject(ProjectEntity.class);

                    // 更新数据库
                    projectService.updateProjectEntity(projectEntity);

                    log.info("成功同步项目 {} 的Redis数据", projectEntity.getProjectId());
                } else {
                    log.warn("Redis中key为{}的数据格式不正确", key);
                }
            } catch (Exception e) {
                log.error("同步Redis数据到数据库时发生错误, key: " + key, e);
            }
        }

        log.info("完成同步Redis数据到数据库");
    }
}
