package com.gaokao.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.gaokao.common.R;
import com.gaokao.entity.ScoreRank;
import com.gaokao.security.RequireRole;
import com.gaokao.service.ScoreRankService;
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
 * 一分一段表
 */
@RestController
@RequestMapping("/api/rank")
@RequiredArgsConstructor
public class ScoreRankController {

    private final ScoreRankService scoreRankService;

    @GetMapping("/page")
    public R<IPage<ScoreRank>> page(@RequestParam(defaultValue = "1") long current,
                                    @RequestParam(defaultValue = "20") long size,
                                    @RequestParam(required = false) String province,
                                    @RequestParam(required = false) Integer year,
                                    @RequestParam(required = false) String subjectGroup,
                                    @RequestParam(required = false) Integer minScore,
                                    @RequestParam(required = false) Integer maxScore) {
        return R.ok(scoreRankService.page(current, size, province, year, subjectGroup, minScore, maxScore));
    }

    @GetMapping("/lookup")
    public R<Map<String, Object>> lookup(@RequestParam String province,
                                         @RequestParam Integer year,
                                         @RequestParam String subjectGroup,
                                         @RequestParam Integer score) {
        return R.ok(scoreRankService.lookup(province, year, subjectGroup, score));
    }

    @GetMapping("/chart")
    public R<List<Map<String, Object>>> chart(@RequestParam String province,
                                              @RequestParam Integer year,
                                              @RequestParam(required = false) String subjectGroup,
                                              @RequestParam(required = false) Integer minScore,
                                              @RequestParam(required = false) Integer maxScore) {
        return R.ok(scoreRankService.chart(province, year, subjectGroup, minScore, maxScore));
    }

    @GetMapping("/options")
    public R<Map<String, Object>> options() {
        return R.ok(scoreRankService.options());
    }

    @GetMapping("/{id}")
    public R<ScoreRank> detail(@PathVariable Long id) {
        return R.ok(scoreRankService.getById(id));
    }

    @PostMapping
    @RequireRole("ADMIN")
    public R<ScoreRank> create(@Valid @RequestBody ScoreRank row) {
        return R.ok("新增成功", scoreRankService.create(row));
    }

    @PutMapping("/{id}")
    @RequireRole("ADMIN")
    public R<ScoreRank> update(@PathVariable Long id, @Valid @RequestBody ScoreRank row) {
        return R.ok("保存成功", scoreRankService.update(id, row));
    }

    @DeleteMapping("/{id}")
    @RequireRole("ADMIN")
    public R<Void> delete(@PathVariable Long id) {
        scoreRankService.delete(id);
        return R.ok("删除成功", null);
    }
}
