package com.gaokao.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.gaokao.common.R;
import com.gaokao.entity.AdmissionScore;
import com.gaokao.security.RequireRole;
import com.gaokao.service.AdmissionScoreService;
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

import java.util.List;
import java.util.Map;

/**
 * 历年分数线管理
 */
@RestController
@RequestMapping("/api/score")
@RequiredArgsConstructor
public class AdmissionScoreController {

    private final AdmissionScoreService scoreService;

    @GetMapping("/page")
    public R<IPage<AdmissionScore>> page(@RequestParam(defaultValue = "1") long current,
                                         @RequestParam(defaultValue = "10") long size,
                                         @RequestParam(required = false) Long universityId,
                                         @RequestParam(required = false) Long majorId,
                                         @RequestParam(required = false) Integer year,
                                         @RequestParam(required = false) String province,
                                         @RequestParam(required = false) String subjectGroup) {
        return R.ok(scoreService.page(current, size, universityId, majorId, year, province, subjectGroup));
    }

    @GetMapping("/trend")
    public R<List<AdmissionScore>> trend(@RequestParam Long universityId,
                                         @RequestParam(required = false) Long majorId,
                                         @RequestParam(required = false) String province) {
        return R.ok(scoreService.trend(universityId, majorId, province));
    }

    @GetMapping("/years")
    public R<List<Integer>> years() {
        return R.ok(scoreService.years());
    }

    @GetMapping("/yearly")
    public R<List<Map<String, Object>>> yearly(@RequestParam(required = false) Long universityId) {
        return R.ok(scoreService.yearlySummary(universityId));
    }

    @GetMapping("/{id}")
    public R<AdmissionScore> detail(@PathVariable Long id) {
        return R.ok(scoreService.getById(id));
    }

    @PostMapping
    @RequireRole("ADMIN")
    public R<AdmissionScore> create(@Valid @RequestBody AdmissionScore score) {
        return R.ok("新增成功", scoreService.create(score));
    }

    @PutMapping("/{id}")
    @RequireRole("ADMIN")
    public R<AdmissionScore> update(@PathVariable Long id, @Valid @RequestBody AdmissionScore score) {
        return R.ok("保存成功", scoreService.update(id, score));
    }

    @DeleteMapping("/{id}")
    @RequireRole("ADMIN")
    public R<Void> delete(@PathVariable Long id) {
        scoreService.delete(id);
        return R.ok("删除成功", null);
    }
}
