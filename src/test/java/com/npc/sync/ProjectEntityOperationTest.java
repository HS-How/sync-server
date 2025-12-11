package com.npc.sync;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.npc.sync.entity.ProjectEntity;
import com.npc.sync.mapper.ProjectMapper;
import com.npc.sync.service.ProjectEntityService;
import com.npc.sync.util.RedisUtil;

@SpringBootTest
public class ProjectEntityOperationTest {
    private static final Logger log = LoggerFactory.getLogger(ProjectEntityOperationTest.class);

    @Autowired
    private RedisUtil redisUtil;
    @Autowired
    private ProjectMapper projectMapper;
    @Autowired
    private ProjectEntityService projectService;

    @Test
    public void testInsertProjectEntity() {
        ProjectEntity projectEntity = new ProjectEntity();
        projectEntity.setProjectId("12345678");
        projectEntity.setIndex("testIndex");
        projectEntity.setLastUpdateTime(OffsetDateTime.now(ZoneId.of("Asia/Shanghai")));

        projectEntity.setCreateTime(OffsetDateTime.now(ZoneId.of("Asia/Shanghai")));

        projectMapper.insert(projectEntity);
    }

    @Test
    public void testUpdateProjectEntity() {
        ProjectEntity projectEntity = new ProjectEntity();
        projectEntity.setProjectId("testProjectId");

        // 获取服务器当前带时区的时间戳
        OffsetDateTime currentTime = OffsetDateTime.now(ZoneId.ofOffset("GMT", ZoneOffset.ofHours(8)));

        projectEntity.setLastUpdateTime(currentTime);

        QueryWrapper<ProjectEntity> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("project_id", projectEntity.getProjectId());

        int updatedRows = projectMapper.update(projectEntity, queryWrapper);

        if (updatedRows == 0) {
            System.out.println("未找到projectId为" + projectEntity.getProjectId() + "的记录，更新失败");
        } else {
            System.out.println("成功更新projectId为" + projectEntity.getProjectId() + "的记录");
        }
    }

    @Test
    public void testSelectProjectEntity() {
        QueryWrapper<ProjectEntity> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("project_id", "testProjectId");

        ProjectEntity projectEntity = projectMapper.selectOne(queryWrapper);

        System.out.println(projectEntity.getLastUpdateTime());
    }

    @Test
    public void testGetProjectIndex() {
        String projectId = "123456";
        try {
            // 先从Redis中获取数据
            Object redisData = redisUtil.get("project:" + projectId + ":entity");
            if (redisData != null) {
                if (redisData instanceof JSONObject) {
                    JSONObject projectEntityJson = (JSONObject) redisData;
                    String index = projectEntityJson.getString("index");
                    if (index != null) {
                        System.out.println("从Redis获取到projectId为" + projectId + "的索引文件");
                        System.out.println(index);
                    }
                } else {
                    log.warn("Redis中projectId为{}的数据格式不正确", projectId);
                }
            }

            // 如果Redis中没有有效数据，则从数据库获取
            ProjectEntity projectEntity = projectService.getProjectEntityByProjectId(projectId);
            if (projectEntity != null) {
                // 将完整的对象存储到Redis中,过期时间为1小时
                redisUtil.set("project:" + projectId + ":entity", projectEntity, 3600);
                log.info("已将projectId为{}的数据更新到Redis", projectId);
                System.out.println(projectEntity.getIndex());
            } else {
                log.warn("未找到projectId为{}的记录", projectId);
            }
        } catch (Exception e) {
            log.error("获取projectId为{}的索引时发生错误", projectId, e);
        }
    }
}
