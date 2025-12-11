package com.npc.sync.service.impl;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.npc.sync.entity.NotificationEntity;
import com.npc.sync.entity.NotificationEntity.NotificationTypeEnum;
import com.npc.sync.mapper.NotificationServiceMapper;
import com.npc.sync.service.NotificationEntityService;
import com.npc.sync.util.RedisUtil;

@Service
public class NotificationEntityServiceImpl implements NotificationEntityService {

    @SuppressWarnings("unused")
    private static final Logger log = LoggerFactory.getLogger(NotificationEntityServiceImpl.class);

    @Autowired
    private NotificationServiceMapper notificationServiceMapper;

    @Autowired
    private RedisUtil redisUtil;
    
    /**
     * 插入多个通知实体
     * 
     * @param notificationEntities 要插入的通知实体列表
     * 
     * 使用此方法批量插入通知实体并更新Redis缓存。
     */
    @Override
    public void insertNotificationEntities(List<NotificationEntity> notificationEntities) {
        Set<NotificationTypeEnum> typesToUpdate = new HashSet<>();
        
        for (NotificationEntity entity : notificationEntities) {
            notificationServiceMapper.insert(entity);
            typesToUpdate.add(entity.getNotificationType());
        }
        
        for (NotificationTypeEnum type : typesToUpdate) {
            updateRedis(type);
        }
    }

    /**
     * 删除通知实体
     * 
     * @param uniqueId 唯一标识符
     * @param types 通知类型列表
     * 
     * 此方法将指定uniqueId的通知实体的状态更新为未注册（UNREGISTERED）。
     * 如果提供了types参数，则只更新指定类型的通知实体。
     * 如果types为空或null，则更新所有类型的通知实体。
     */
    @Override
    public void deleteNotificationEntity(String uniqueId, List<NotificationEntity.NotificationTypeEnum> types) {
        NotificationEntity updateEntity = new NotificationEntity();
        updateEntity.setNotificationStatus(NotificationEntity.NotificationStatusEnum.UNREGISTERED);
        
        QueryWrapper<NotificationEntity> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("unique_id", uniqueId);
        
        if (types != null && !types.isEmpty()) {
            queryWrapper.in("notification_type", types);
        }
        notificationServiceMapper.update(updateEntity, queryWrapper);
        
        // 更新Redis
        if (types == null || types.isEmpty()) {
            for (NotificationTypeEnum type : NotificationTypeEnum.values()) {
                updateRedis(type);
            }
        } else {
            for (NotificationTypeEnum type : types) {
                updateRedis(type);
            }
        }
    }

    @Override
    public List<NotificationEntity> getNotificationsByType(NotificationTypeEnum type) {
        QueryWrapper<NotificationEntity> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("notification_type", type.getValue())
                    .eq("notification_status", NotificationEntity.NotificationStatusEnum.REGISTERED.getValue());
        return notificationServiceMapper.selectList(queryWrapper);
    }

    @Override
    public void syncNotificationsToRedis() {
        for (NotificationTypeEnum type : NotificationTypeEnum.values()) {
            updateRedis(type);
        }
    }

    private void updateRedis(NotificationTypeEnum type) {
        List<NotificationEntity> notifications = getNotificationsByType(type);
        String redisKey = "notifications:" + type.name();
        
        // 创建一个包含地址、端口和协议的列表
        List<String> addressPortList = notifications.stream()
            .map(n -> (n.getHttps() ? "https://" : "http://") + n.getAddress() + ":" + n.getPort())
            .collect(Collectors.toList());
        
        // 将地址:端口列表转换为JSON字符串
        String jsonAddressPortList = JSON.toJSONString(addressPortList);

        redisUtil.set(redisKey, jsonAddressPortList);
    }
}
