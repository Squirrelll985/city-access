package com.example.studentmanagement.controller;

import com.example.studentmanagement.common.ApiResponse;
import com.example.studentmanagement.common.OpLog;
import com.example.studentmanagement.common.RequireRole;
import com.example.studentmanagement.dto.CourseRequest;
import com.example.studentmanagement.entity.Course;
import com.example.studentmanagement.service.CourseService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/courses")
public class CourseController {

    private final CourseService courseService;

    public CourseController(CourseService courseService) {
        this.courseService = courseService;
    }

    @GetMapping
    public ApiResponse<List<Course>> list(@RequestParam(required = false, defaultValue = "") String keyword,
                                          @RequestParam(required = false, defaultValue = "") String semester) {
        return ApiResponse.ok(courseService.list(keyword, semester));
    }

    @GetMapping("/semesters")
    public ApiResponse<List<String>> semesters() {
        return ApiResponse.ok(courseService.semesters());
    }

    @GetMapping("/{id}")
    public ApiResponse<Course> detail(@PathVariable Long id) {
        return ApiResponse.ok(courseService.get(id));
    }

    @PostMapping
    @OpLog(module = "课程管理", action = "新增课程")
    public ApiResponse<Course> create(@Valid @RequestBody CourseRequest request) {
        return ApiResponse.ok("新增成功", courseService.create(request));
    }

    @PutMapping("/{id}")
    @OpLog(module = "课程管理", action = "修改课程")
    public ApiResponse<Course> update(@PathVariable Long id, @Valid @RequestBody CourseRequest request) {
        return ApiResponse.ok("修改成功", courseService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @RequireRole("ADMIN")
    @OpLog(module = "课程管理", action = "删除课程")
    public ApiResponse<?> delete(@PathVariable Long id) {
        courseService.delete(id);
        return ApiResponse.ok("删除成功（该课程成绩一并删除）", null);
    }
}
