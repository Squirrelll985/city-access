package com.example.studentmanagement.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/** 成绩录入 / 修改请求。 */
@Data
public class ScoreRequest {
    @NotNull(message = "请选择学生")
    private Long studentId;

    @NotNull(message = "请选择课程")
    private Long courseId;

    @NotNull(message = "请输入成绩")
    @DecimalMin(value = "0", message = "成绩不能小于 0")
    @DecimalMax(value = "100", message = "成绩不能大于 100")
    private BigDecimal score;

    private LocalDate examDate;
    private String remark;
}
