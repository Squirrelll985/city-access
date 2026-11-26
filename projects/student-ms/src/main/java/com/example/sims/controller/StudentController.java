package com.example.sims.controller;

import com.example.sims.common.PageResult;
import com.example.sims.common.Result;
import com.example.sims.entity.Student;
import com.example.sims.service.StudentService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 学生信息管理接口（仅管理员）
 */
@RestController
@RequestMapping("/api/admin/students")
public class StudentController {

    private final StudentService studentService;

    public StudentController(StudentService studentService) {
        this.studentService = studentService;
    }

    /** 条件分页查询：支持学号/姓名/电话关键字、班级、性别、学籍状态 */
    @GetMapping
    public Result<PageResult<Student>> list(@RequestParam(required = false) String keyword,
                                            @RequestParam(required = false) Integer classId,
                                            @RequestParam(required = false) String gender,
                                            @RequestParam(required = false) Integer status,
                                            @RequestParam(defaultValue = "1") int page,
                                            @RequestParam(defaultValue = "10") int size) {
        return Result.ok(studentService.page(keyword, classId, gender, status, page, size));
    }

    @GetMapping("/{id}")
    public Result<Student> detail(@PathVariable Integer id) {
        return Result.ok(studentService.getById(id));
    }

    /** 按班级查询学生（成绩批量录入页面使用） */
    @GetMapping("/by-class/{classId}")
    public Result<List<Student>> byClass(@PathVariable Integer classId) {
        return Result.ok(studentService.listByClass(classId));
    }

    @PostMapping
    public Result<Void> create(@Valid @RequestBody Student student) {
        studentService.create(student);
        return Result.ok("学生信息添加成功", null);
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Integer id, @Valid @RequestBody Student student) {
        student.setId(id);
        studentService.update(student);
        return Result.ok("学生信息修改成功", null);
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Integer id) {
        studentService.delete(id);
        return Result.ok("学生信息删除成功", null);
    }
}
