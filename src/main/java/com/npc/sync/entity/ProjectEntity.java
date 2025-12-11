package com.npc.sync.entity;

import java.time.OffsetDateTime;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.EnumValue;
import lombok.Data;

@Data
@TableName("public.npc_project")
public class ProjectEntity {

    public enum StatusEnum {
        INITIALIZED(1), UPLOADING(2), FULL(3), PRE_DELETE(4), DELETED(5);

        @EnumValue
        private final int value;

        StatusEnum(int value) {
            this.value = value;
        }

        public int getValue() {
            return value;
        }
    }

    @TableId
    private Integer id;
    private String projectId;
    private String index;
    private OffsetDateTime lastUpdateTime;
    private OffsetDateTime createTime;
    private String alias;
    private String rootPath;
    private Long size;
    private StatusEnum status;
}
