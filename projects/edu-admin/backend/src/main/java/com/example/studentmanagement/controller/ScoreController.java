package com.example.studentmanagement.controller;

import com.example.studentmanagement.common.*;
import com.example.studentmanagement.dto.IdsRequest;
import com.example.studentmanagement.dto.ScoreQuery;
import com.example.studentmanagement.dto.ScoreRequest;
import com.example.studentmanagement.entity.Score;
import com.example.studentmanagement.service.ScoreService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/scores")
public class ScoreController {

    private final ScoreService scoreService;

    public ScoreController(ScoreService scoreService) {
        this.scoreService = scoreService;
    }

    @GetMapping
    public ApiResponse<PageResult<Score>> list(ScoreQuery query) {
        return ApiResponse.ok(scoreService.page(query));
    }

    @PostMapping
    @OpLog(module = "成绩管理", action = "录入成绩")
    public ApiResponse<?> save(@Valid @RequestBody ScoreRequest request) {
        ScoreService.SaveResult result = scoreService.save(request);
        String message = result.updated() ? "该学生已有该课程成绩，已更新为 " + result.score().getScore() + " 分" : "成绩录入成功";
        return ApiResponse.ok(message, result.score());
    }

    @PutMapping("/{id}")
    @OpLog(module = "成绩管理", action = "修改成绩")
    public ApiResponse<Score> update(@PathVariable Long id, @Valid @RequestBody ScoreRequest request) {
        return ApiResponse.ok("修改成功", scoreService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @RequireRole("ADMIN")
    @OpLog(module = "成绩管理", action = "删除成绩")
    public ApiResponse<?> delete(@PathVariable Long id) {
        scoreService.delete(id);
        return ApiResponse.ok("删除成功", null);
    }

    @PostMapping("/batch-delete")
    @RequireRole("ADMIN")
    @OpLog(module = "成绩管理", action = "批量删除成绩")
    public ApiResponse<?> batchDelete(@Valid @RequestBody IdsRequest request) {
        int count = scoreService.batchDelete(request.getIds());
        return ApiResponse.ok("已删除 " + count + " 条成绩记录", null);
    }

    @GetMapping("/stats")
    public ApiResponse<Map<String, Object>> stats(@RequestParam Long courseId) {
        return ApiResponse.ok(scoreService.stats(courseId));
    }

    @GetMapping("/ranking")
    public ApiResponse<List<?>> ranking(@RequestParam(required = false) Long classId,
                                        @RequestParam(required = false, defaultValue = "10") int limit) {
        return ApiResponse.ok(scoreService.ranking(classId, limit));
    }

    @GetMapping("/export")
    @OpLog(module = "成绩管理", action = "导出成绩")
    public ResponseEntity<byte[]> export(ScoreQuery query) {
        byte[] data = ExcelUtils.exportScores(scoreService.export(query));
        String filename = "成绩表_" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + ".xlsx";
        return FileDownload.xlsx(data, filename);
    }
}
