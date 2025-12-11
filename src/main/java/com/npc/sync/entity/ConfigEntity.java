package com.npc.sync.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;

@Data
@TableName("public.npc_config")
public class ConfigEntity {
    @TableId
    private Integer id;
    private String configKey;
    private String configValue;
    private String remark;
}
