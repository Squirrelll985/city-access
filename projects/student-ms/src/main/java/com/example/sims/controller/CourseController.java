package com.example.sims.controller;

import com.example.sims.common.PageResult;
import com.example.sims.common.Result;
import com.example.sims.entity.Course;
import com.example.sims.service.CourseService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 课程管理接口（仅管理员）
 */
@RestController
@RequestMapping("/api/admin/courses")
public class CourseController {

    private final CourseService courseService;

    public CourseController(CourseService courseService) {
        this.courseService = courseService;
    }

    @GetMapping
    public Result<PageResult<Course>> list(@RequestParam(required = false) String keyword,
                                           @RequestParam(defaultValue = "1") int page,
                                           @RequestParam(defaultValue = "10") int size) {
        return Result.ok(courseService.page(keyword, page, size));
    }

    @GetMapping("/all")
    public Result<List<Course>> all() {
        return Result.ok(courseService.listAll());
    }

    @GetMapping("/{id}")
    public Result<Course> detail(@PathVariable Integer id) {
        return Result.ok(courseService.getById(id));
    }

    @PostMapping
    public Result<Void> create(@Valid @RequestBody Course course) {
        courseService.create(course);
        return Result.ok("课程添加成功", null);
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Integer id, @Valid @RequestBody Course course) {
        course.setId(id);
        courseService.update(course);
        return Result.ok("课程修改成功", null);
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Integer id) {
        courseService.delete(id);
        return Result.ok("课程删除成功", null);
    }
}
