package com.npc.sync.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;

@Data
@TableName("public.npc_file")
public class FileEntity {
    @TableId
    private Integer id;
    private String fileId;
    private String fileName;
    private String filePath;
    private String fileAlias;
    private String fileType;
    private int type;
    private long fileSize;
}
