package com.lab.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 审批请求（预约审批 / 耗材领用审批共用）
 */
@Data
public class AuditDTO {

    /** true 通过，false 驳回 */
    @NotNull(message = "请选择审批结果")
    private Boolean approve;

    /** 审批意见（驳回时必填） */
    @Size(max = 255, message = "审批意见不能超过 255 个字符")
    private String reason;
}
