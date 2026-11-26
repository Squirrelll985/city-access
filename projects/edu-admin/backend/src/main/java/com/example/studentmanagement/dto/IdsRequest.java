package com.example.studentmanagement.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

/** 批量操作请求体。 */
@Data
public class IdsRequest {
    @NotEmpty(message = "请选择要操作的记录")
    private List<Long> ids;
}
