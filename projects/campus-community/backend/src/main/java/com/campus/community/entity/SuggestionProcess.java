package com.campus.community.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("suggestion_process")
public class SuggestionProcess {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long suggestionId;
    private Long operatorId;
    private String action;
    private String description;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
