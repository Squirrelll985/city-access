package com.gaokao.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.gaokao.common.R;
import com.gaokao.entity.CollegeMajor;
import com.gaokao.security.RequireRole;
import com.gaokao.service.MajorService;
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

/**
 * 专业管理（院校开设关系 + 专业库）
 */
@RestController
@RequestMapping("/api/major")
@RequiredArgsConstructor
public class MajorController {

    private final MajorService majorService;

    @GetMapping("/page")
    public R<IPage<CollegeMajor>> page(@RequestParam(defaultValue = "1") long current,
                                       @RequestParam(defaultValue = "10") long size,
                                       @RequestParam(required = false) Long universityId,
                                       @RequestParam(required = false) String keyword,
                                       @RequestParam(required = false) String category,
                                       @RequestParam(required = false) Integer isNew,
                                       @RequestParam(required = false) Integer isStopped) {
        return R.ok(majorService.page(current, size, universityId, keyword, category, isNew, isStopped));
    }

    @GetMapping("/{id}")
    public R<CollegeMajor> detail(@PathVariable Long id) {
        return R.ok(majorService.getById(id));
    }

    @PostMapping
    @RequireRole("ADMIN")
    public R<CollegeMajor> create(@RequestBody CollegeMajor body) {
        return R.ok("新增成功", majorService.create(body));
    }

    @PutMapping("/{id}")
    @RequireRole("ADMIN")
    public R<CollegeMajor> update(@PathVariable Long id, @RequestBody CollegeMajor body) {
        return R.ok("保存成功", majorService.update(id, body));
    }

    @DeleteMapping("/{id}")
    @RequireRole("ADMIN")
    public R<Void> delete(@PathVariable Long id) {
        majorService.delete(id);
        return R.ok("删除成功", null);
    }
}
