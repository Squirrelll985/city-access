package com.gaokao.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.gaokao.common.R;
import com.gaokao.entity.University;
import com.gaokao.security.RequireRole;
import com.gaokao.service.UniversityService;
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
 * 院校管理：所有角色可查，仅管理员可增删改
 */
@RestController
@RequestMapping("/api/university")
@RequiredArgsConstructor
public class UniversityController {

    private final UniversityService universityService;

    @GetMapping("/page")
    public R<IPage<University>> page(@RequestParam(defaultValue = "1") long current,
                                    @RequestParam(defaultValue = "10") long size,
                                    @RequestParam(required = false) String keyword,
                                    @RequestParam(required = false) String province,
                                    @RequestParam(required = false) String level,
                                    @RequestParam(required = false) String type) {
        return R.ok(universityService.page(current, size, keyword, province, level, type));
    }

    @GetMapping("/options")
    public R<List<Map<String, Object>>> options() {
        return R.ok(universityService.options());
    }

    @GetMapping("/provinces")
    public R<List<String>> provinces() {
        return R.ok(universityService.provinces());
    }

    @GetMapping("/{id}")
    public R<University> detail(@PathVariable Long id) {
        return R.ok(universityService.getById(id));
    }

    @PostMapping
    @RequireRole("ADMIN")
    public R<University> create(@Valid @RequestBody University university) {
        return R.ok("新增成功", universityService.create(university));
    }

    @PutMapping("/{id}")
    @RequireRole("ADMIN")
    public R<University> update(@PathVariable Long id, @Valid @RequestBody University university) {
        return R.ok("保存成功", universityService.update(id, university));
    }

    @DeleteMapping("/{id}")
    @RequireRole("ADMIN")
    public R<Void> delete(@PathVariable Long id) {
        universityService.delete(id);
        return R.ok("删除成功", null);
    }
}
