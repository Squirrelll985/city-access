package com.example.studentmanagement.controller;

import com.example.studentmanagement.common.*;
import com.example.studentmanagement.dto.IdsRequest;
import com.example.studentmanagement.dto.StudentDetail;
import com.example.studentmanagement.dto.StudentQuery;
import com.example.studentmanagement.dto.StudentRequest;
import com.example.studentmanagement.entity.Student;
import com.example.studentmanagement.service.StudentService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/students")
public class StudentController {

    private final StudentService studentService;

    public StudentController(StudentService studentService) {
        this.studentService = studentService;
    }

    @GetMapping
    public ApiResponse<PageResult<Student>> list(StudentQuery query) {
        return ApiResponse.ok(studentService.page(query));
    }

    @GetMapping("/majors")
    public ApiResponse<List<String>> majors() {
        return ApiResponse.ok(studentService.majors());
    }

    @GetMapping("/{id}")
    public ApiResponse<StudentDetail> detail(@PathVariable Long id) {
        return ApiResponse.ok(studentService.detail(id));
    }

    @PostMapping
    @OpLog(module = "学生管理", action = "新增学生")
    public ApiResponse<Student> create(@Valid @RequestBody StudentRequest request) {
        return ApiResponse.ok("新增成功", studentService.create(request));
    }

    @PutMapping("/{id}")
    @OpLog(module = "学生管理", action = "修改学生")
    public ApiResponse<Student> update(@PathVariable Long id, @Valid @RequestBody StudentRequest request) {
        return ApiResponse.ok("修改成功", studentService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @RequireRole("ADMIN")
    @OpLog(module = "学生管理", action = "删除学生")
    public ApiResponse<?> delete(@PathVariable Long id) {
        studentService.delete(id);
        return ApiResponse.ok("删除成功", null);
    }

    @PostMapping("/batch-delete")
    @RequireRole("ADMIN")
    @OpLog(module = "学生管理", action = "批量删除学生")
    public ApiResponse<?> batchDelete(@Valid @RequestBody IdsRequest request) {
        int count = studentService.batchDelete(request.getIds());
        return ApiResponse.ok("已删除 " + count + " 条学生记录", null);
    }

    @GetMapping("/export")
    @OpLog(module = "学生管理", action = "导出学生")
    public ResponseEntity<byte[]> export(StudentQuery query) {
        byte[] data = ExcelUtils.exportStudents(studentService.export(query));
        String filename = "学生信息_" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + ".xlsx";
        return FileDownload.xlsx(data, filename);
    }

    @GetMapping("/template")
    public ResponseEntity<byte[]> template() {
        return FileDownload.xlsx(ExcelUtils.studentTemplate(), "学生导入模板.xlsx");
    }

    @PostMapping("/import")
    @OpLog(module = "学生管理", action = "导入学生")
    public ApiResponse<Map<String, Object>> importExcel(@RequestParam("file") MultipartFile file) {
        Map<String, Object> result = studentService.importExcel(file);
        return ApiResponse.ok("导入完成：成功 " + result.get("successCount")
                + " 条，跳过 " + result.get("skipCount") + " 条，失败 " + result.get("failCount") + " 条", result);
    }
}
