package com.example.studentmanagement.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

/** 课程新增 / 修改请求。 */
@Data
public class CourseRequest {
    @NotBlank(message = "课程编号不能为空")
    private String courseNo;

    @NotBlank(message = "课程名称不能为空")
    private String courseName;

    @NotNull(message = "学分不能为空")
    @DecimalMin(value = "0.5", message = "学分至少为 0.5")
    private BigDecimal credit;

    @Min(value = 1, message = "学时必须大于 0")
    private Integer hours;

    private String teacher;

    @NotBlank(message = "开课学期不能为空")
    private String semester;

    private String courseType = "必修";
}
