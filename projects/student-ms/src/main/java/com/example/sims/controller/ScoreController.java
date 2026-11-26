package com.example.sims.controller;

import com.example.sims.common.PageResult;
import com.example.sims.common.Result;
import com.example.sims.dto.ScoreItemDTO;
import com.example.sims.entity.Score;
import com.example.sims.service.ScoreService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 成绩管理接口（仅管理员）
 */
@RestController
@RequestMapping("/api/admin/scores")
public class ScoreController {

    private final ScoreService scoreService;

    public ScoreController(ScoreService scoreService) {
        this.scoreService = scoreService;
    }

    /** 条件分页查询成绩 */
    @GetMapping
    public Result<PageResult<Score>> list(@RequestParam(required = false) String keyword,
                                          @RequestParam(required = false) Integer classId,
                                          @RequestParam(required = false) Integer courseId,
                                          @RequestParam(required = false) String term,
                                          @RequestParam(defaultValue = "1") int page,
                                          @RequestParam(defaultValue = "10") int size) {
        return Result.ok(scoreService.page(keyword, classId, courseId, term, page, size));
    }

    @GetMapping("/{id}")
    public Result<Score> detail(@PathVariable Integer id) {
        return Result.ok(scoreService.getById(id));
    }

    /** 已录入的学期列表 */
    @GetMapping("/terms")
    public Result<List<String>> terms() {
        return Result.ok(scoreService.listTerms());
    }

    /** 成绩分数段分布 */
    @GetMapping("/distribution")
    public Result<Map<String, Object>> distribution() {
        return Result.ok(scoreService.distribution());
    }

    @PostMapping
    public Result<Void> create(@Valid @RequestBody Score score) {
        scoreService.create(score);
        return Result.ok("成绩录入成功", null);
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Integer id, @Valid @RequestBody Score score) {
        score.setId(id);
        scoreService.update(score);
        return Result.ok("成绩修改成功", null);
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Integer id) {
        scoreService.delete(id);
        return Result.ok("成绩删除成功", null);
    }

    /** 批量录入某一班级某门课程的成绩 */
    @PostMapping("/batch")
    public Result<Map<String, Object>> batch(@Valid @RequestBody List<ScoreItemDTO> items) {
        Map<String, Object> result = scoreService.batchSave(items);
        return Result.ok("成绩保存成功：新增 " + result.get("insertCount")
                + " 条，更新 " + result.get("updateCount") + " 条", result);
    }
}
