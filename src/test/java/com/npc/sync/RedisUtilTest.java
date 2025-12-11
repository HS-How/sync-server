package com.npc.sync;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.OffsetDateTime;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.alibaba.fastjson2.JSONObject;
import com.npc.sync.entity.ProjectEntity;
import com.npc.sync.service.ProjectEntityService;
import com.npc.sync.util.RedisUtil;

@SpringBootTest
public class RedisUtilTest {

    @Autowired
    private RedisUtil redisUtil;
    @Autowired
    private ProjectEntityService projectService;

    @Test
    public void testStringOperations() {
        String key = "testKey";
        String value = "testValue";

        // 测试设置值
        assertTrue(redisUtil.set(key, value));

        // 测试获取值
        assertEquals(value, redisUtil.get(key));

        // 测试删除值
        redisUtil.del(key);
        assertNull(redisUtil.get(key));
    }

    @Test
    public void testExpire() {
        String key = "expireKey";
        String value = "expireValue";

        // 设置值并设置过期时间
        assertTrue(redisUtil.set(key, value, 1)); // 1秒后过期

        // 立即获取值
        assertEquals(value, redisUtil.get(key));

        // 等待2秒
        try {
            Thread.sleep(2000);
        } catch (InterruptedException e) {
            e.printStackTrace();
        }

        // 2秒后获取值,应该为null
        assertNull(redisUtil.get(key));
    }

    @Test
    public void testHashOperations() {
        String key = "hashKey";
        String item = "hashItem";
        String value = "hashValue";

        // 测试设置hash值
        assertTrue(redisUtil.hset(key, item, value));

        // 测试获取hash值
        assertEquals(value, redisUtil.hget(key, item));

        // 测试删除hash值
        redisUtil.hdel(key, item);
        assertNull(redisUtil.hget(key, item));
    }

    @Test
    public void testNotification() {
        String fullUploadSuccess = (String) redisUtil.get("project:" + "123456" + ":fullUploadSuccess");
        if (fullUploadSuccess != null && "true".equals(fullUploadSuccess)) {
            System.out.println("发送通知");
        } else {
            System.out.println("不发送通知");
        }

        redisUtil.set("project:" + "123456" + ":fullUploadSuccess", "true", -1);
        fullUploadSuccess = (String) redisUtil.get("project:" + "123456" + ":fullUploadSuccess");
        if (fullUploadSuccess != null && "true".equals(fullUploadSuccess)) {
            System.out.println("发送通知");
        } else {
            System.out.println("不发送通知");
        }
    }

    @Test
    public void testSetAndGetProjectEntity() {
        ProjectEntity projectEntity = new ProjectEntity();
        projectEntity.setProjectId("12345678");
        projectEntity.setIndex("12345678");
        projectEntity.setCreateTime(OffsetDateTime.now());
        projectEntity.setLastUpdateTime(OffsetDateTime.now());
        System.out.println(projectEntity);
        
        // 将ProjectEntity存储到Redis中
        String key = "project:" + projectEntity.getProjectId()+":entity";
        assertTrue(redisUtil.set(key, projectEntity));

        // 从Redis中获取JSONObject
        JSONObject jsonObject = (JSONObject) redisUtil.get(key);
        System.out.println(jsonObject);

        // 将JSONObject转换为ProjectEntity
        ProjectEntity projectEntity2 = jsonObject.toJavaObject(ProjectEntity.class);
        System.out.println(projectEntity2);
    }


    @Test
    public void testSyncRedisToDb() {
        System.out.println("开始同步Redis数据到数据库");

        Set<String> keys = redisUtil.keys("project:*:entity");
        for (String key : keys) {
            try {
                Object redisData = redisUtil.get(key);
                if (redisData instanceof JSONObject) {
                    JSONObject jsonObject = (JSONObject) redisData;
                    ProjectEntity projectEntity = jsonObject.toJavaObject(ProjectEntity.class);
                    
                    // 更新数据库
                    projectService.updateProjectEntity(projectEntity);
                    System.out.println("成功同步项目 " + projectEntity.getProjectId() + " 的数据到数据库");
                } else {
                    System.out.println("Redis中key为" + key + "的数据格式不正确");
                }
            } catch (Exception e) {
                System.out.println("同步Redis数据到数据库时发生错误, key: " + key);
                e.printStackTrace();
            }
        }

        System.out.println("完成同步Redis数据到数据库");
    }
}
