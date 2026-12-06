package com.material.platform.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("sys_backup_record")
public class SysBackupRecord {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String backupName;
    private String backupPath;
    private LocalDateTime backupTime;
    private Long operatorId;
    private Long fileSize;
    private String remark;
}
