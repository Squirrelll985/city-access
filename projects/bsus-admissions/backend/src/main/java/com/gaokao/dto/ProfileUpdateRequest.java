package com.gaokao.dto;

import lombok.Data;

/**
 * 修改个人高考信息 / 个人资料
 */
@Data
public class ProfileUpdateRequest {

    private String realName;

    private String province;

    private Integer score;

    private Integer rankNo;

    private String subjects;
}
