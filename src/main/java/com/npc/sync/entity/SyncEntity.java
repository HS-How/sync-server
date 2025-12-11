package com.npc.sync.entity;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;

@Data
@TableName("public.npc_sync")
public class SyncEntity {

    public enum ProjectTypeEnum {
        NORMAL(1), SHUSHAN(2);

        @EnumValue
        private final int value;

        ProjectTypeEnum(int value) {
            this.value = value;
        }

        public int getValue() {
            return value;
        }
    }

    @TableId
    private Integer id;
    private String enterpriseId;
    private String userId;
    private String projectId;
    private String projectName;
    private ProjectTypeEnum projectType;
}
