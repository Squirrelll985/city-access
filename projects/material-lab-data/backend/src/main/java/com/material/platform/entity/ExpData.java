package com.material.platform.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("exp_data")
public class ExpData {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long projectId;
    private String sampleNo;
    private String batchNo;
    private LocalDate testDate;
    /** JSON 动态字段 */
    private String dataJson;
    private Integer isAbnormal;
    private String abnormalDesc;
    private Long inputUserId;
    private LocalDateTime inputTime;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
