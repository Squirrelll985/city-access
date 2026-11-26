package com.example.sims.controller;

import com.example.sims.common.PageResult;
import com.example.sims.common.Result;
import com.example.sims.entity.Clazz;
import com.example.sims.service.ClazzService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 班级管理接口（仅管理员）
 */
@RestController
@RequestMapping("/api/admin/classes")
public class ClazzController {

    private final ClazzService clazzService;

    public ClazzController(ClazzService clazzService) {
        this.clazzService = clazzService;
    }

    /** 分页查询班级列表 */
    @GetMapping
    public Result<PageResult<Clazz>> list(@RequestParam(required = false) String keyword,
                                          @RequestParam(defaultValue = "1") int page,
                                          @RequestParam(defaultValue = "10") int size) {
        return Result.ok(clazzService.page(keyword, page, size));
    }

    /** 查询全部班级（用于下拉框） */
    @GetMapping("/all")
    public Result<List<Clazz>> all() {
        return Result.ok(clazzService.listAll());
    }

    @GetMapping("/{id}")
    public Result<Clazz> detail(@PathVariable Integer id) {
        return Result.ok(clazzService.getById(id));
    }

    @PostMapping
    public Result<Void> create(@Valid @RequestBody Clazz clazz) {
        clazzService.create(clazz);
        return Result.ok("班级添加成功", null);
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Integer id, @Valid @RequestBody Clazz clazz) {
        clazz.setId(id);
        clazzService.update(clazz);
        return Result.ok("班级修改成功", null);
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Integer id) {
        clazzService.delete(id);
        return Result.ok("班级删除成功", null);
    }
}
