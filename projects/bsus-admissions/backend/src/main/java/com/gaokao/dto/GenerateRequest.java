package com.gaokao.dto;

import lombok.Data;

/** 志愿生成参数 */
@Data
public class GenerateRequest {

    private String province = "浙江";
    private Integer score;
    private Integer rankNo;
    private String subjects;

    /** 院校等级偏好，逗号分隔：985,211,双一流,公办,民办 */
    private String levelPref;

    /** 专业大类偏好，逗号分隔 */
    private String majorPref;

    /** 城市 / 省份偏好，逗号分隔 */
    private String cityPref;

    /** 生成条数上限，默认 96 */
    private Integer limit = 96;
}
