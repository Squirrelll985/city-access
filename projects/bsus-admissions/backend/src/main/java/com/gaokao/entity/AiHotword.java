package com.gaokao.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** 高频问讯词条 */
@Data
@TableName("ai_hotword")
public class AiHotword {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String word;

    private Integer clickCount;

    private Integer sort;
}
