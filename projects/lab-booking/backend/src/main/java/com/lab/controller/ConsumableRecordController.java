package com.lab.controller;

import com.lab.common.PageResult;
import com.lab.common.Result;
import com.lab.dto.AuditDTO;
import com.lab.service.ConsumableRecordService;
import com.lab.vo.RecordVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 耗材出入库 / 领用记录接口
 */
@RestController
@RequestMapping("/api/consumable-records")
@RequiredArgsConstructor
public class ConsumableRecordController {

    private final ConsumableRecordService recordService;

    /** 我的领用记录分页 */
    @GetMapping("/my")
    public Result<PageResult<RecordVO>> myPage(@RequestParam(defaultValue = "1") long page,
                                               @RequestParam(defaultValue = "10") long size,
                                               @RequestParam(required = false) String status,
                                               @RequestParam(required = false) String type) {
        return Result.success(recordService.myPage(page, size, status, type));
    }

    /** 管理员记录分页 */
    @GetMapping
    public Result<PageResult<RecordVO>> adminPage(@RequestParam(defaultValue = "1") long page,
                                                  @RequestParam(defaultValue = "10") long size,
                                                  @RequestParam(required = false) String status,
                                                  @RequestParam(required = false) String type,
                                                  @RequestParam(required = false) String keyword) {
        return Result.success(recordService.adminPage(page, size, status, type, keyword));
    }

    /** 审批（通过时校验并扣减库存） */
    @PutMapping("/{id}/audit")
    public Result<Void> audit(@PathVariable Long id, @Valid @RequestBody AuditDTO dto) {
        recordService.audit(id, dto);
        return Result.success();
    }
}
