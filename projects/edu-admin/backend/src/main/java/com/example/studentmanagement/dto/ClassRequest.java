package com.example.studentmanagement.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/** 班级新增 / 修改请求。 */
@Data
public class ClassRequest {
    @NotBlank(message = "班级编号不能为空")
    private String classNo;

    @NotBlank(message = "班级名称不能为空")
    private String className;

    @NotNull(message = "年级不能为空")
    @Min(value = 1900, message = "年级不合法")
    @Max(value = 2100, message = "年级不合法")
    private Integer gradeYear;

    @NotBlank(message = "专业不能为空")
    private String major;

    private String headTeacher;
    private String remark;
}
