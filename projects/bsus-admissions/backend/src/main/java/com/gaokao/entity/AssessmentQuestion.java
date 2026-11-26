package com.gaokao.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Arrays;
import java.util.List;

/** 测评题目 */
@Data
@TableName("assessment_question")
public class AssessmentQuestion {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Integer questionNo;

    private String content;

    /** 选项配置，形如 A 非常符合|B 比较符合|C 不太确定|D 不太符合|E 完全不符合 */
    private String options;

    /** 维度 EI / SN / TF / JP */
    private String dimension;

    /** 正向选项对应的字母 I/N/F/J */
    private String positivePole;

    private Integer sort;

    /** 前端用：选项数组 */
    public List<String> getOptionList() {
        return options == null ? List.of() : Arrays.asList(options.split("\\|"));
    }
}
