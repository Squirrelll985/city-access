package com.example.studentmanagement.controller;

import com.example.studentmanagement.common.ApiResponse;
import com.example.studentmanagement.common.OpLog;
import com.example.studentmanagement.common.RequireRole;
import com.example.studentmanagement.dto.ClassRequest;
import com.example.studentmanagement.entity.SchoolClass;
import com.example.studentmanagement.service.ClassService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/classes")
public class ClassController {

    private final ClassService classService;

    public ClassController(ClassService classService) {
        this.classService = classService;
    }

    @GetMapping
    public ApiResponse<List<SchoolClass>> list(@RequestParam(required = false, defaultValue = "") String keyword) {
        return ApiResponse.ok(classService.list(keyword));
    }

    @GetMapping("/{id}")
    public ApiResponse<SchoolClass> detail(@PathVariable Long id) {
        return ApiResponse.ok(classService.get(id));
    }

    @PostMapping
    @OpLog(module = "班级管理", action = "新增班级")
    public ApiResponse<SchoolClass> create(@Valid @RequestBody ClassRequest request) {
        return ApiResponse.ok("新增成功", classService.create(request));
    }

    @PutMapping("/{id}")
    @OpLog(module = "班级管理", action = "修改班级")
    public ApiResponse<SchoolClass> update(@PathVariable Long id, @Valid @RequestBody ClassRequest request) {
        return ApiResponse.ok("修改成功", classService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @RequireRole("ADMIN")
    @OpLog(module = "班级管理", action = "删除班级")
    public ApiResponse<?> delete(@PathVariable Long id) {
        classService.delete(id);
        return ApiResponse.ok("删除成功", null);
    }
}
