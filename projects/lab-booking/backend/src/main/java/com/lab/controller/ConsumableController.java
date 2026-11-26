package com.lab.controller;

import com.lab.common.PageResult;
import com.lab.common.Result;
import com.lab.dto.ApplyDTO;
import com.lab.dto.ConsumableDTO;
import com.lab.dto.StockDTO;
import com.lab.entity.Consumable;
import com.lab.service.ConsumableService;
import com.lab.vo.RecordVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 耗材接口：维护与出入库仅管理员，领用申请所有登录用户可用
 */
@RestController
@RequestMapping("/api/consumables")
@RequiredArgsConstructor
public class ConsumableController {

    private final ConsumableService consumableService;

    /** 耗材分页 */
    @GetMapping
    public Result<PageResult<Consumable>> page(@RequestParam(defaultValue = "1") long page,
                                               @RequestParam(defaultValue = "10") long size,
                                               @RequestParam(required = false) String keyword) {
        return Result.success(consumableService.page(page, size, keyword));
    }

    /** 新增耗材 */
    @PostMapping
    public Result<Consumable> create(@Valid @RequestBody ConsumableDTO dto) {
        return Result.success(consumableService.create(dto));
    }

    /** 修改耗材 */
    @PutMapping("/{id}")
    public Result<Consumable> update(@PathVariable Long id, @Valid @RequestBody ConsumableDTO dto) {
        return Result.success(consumableService.update(id, dto));
    }

    /** 删除耗材 */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        consumableService.delete(id);
        return Result.success();
    }

    /** 管理员出入库：直接改库存并写 APPROVED 记录 */
    @PostMapping("/{id}/stock")
    public Result<RecordVO> stock(@PathVariable Long id, @Valid @RequestBody StockDTO dto) {
        return Result.success(consumableService.stock(id, dto));
    }

    /** 学生领用申请 -> PENDING 记录 */
    @PostMapping("/apply")
    public Result<RecordVO> apply(@Valid @RequestBody ApplyDTO dto) {
        return Result.success(consumableService.apply(dto));
    }
}
