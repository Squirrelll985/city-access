package com.gaokao.controller;

import com.gaokao.common.R;
import com.gaokao.entity.UniversityDorm;
import com.gaokao.security.RequireRole;
import com.gaokao.service.DormService;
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

/**
 * 院校宿舍房型
 */
@RestController
@RequestMapping("/api/dorm")
@RequiredArgsConstructor
public class DormController {

    private final DormService dormService;

    @GetMapping("/list")
    public R<List<UniversityDorm>> list(@RequestParam Long universityId) {
        return R.ok(dormService.listByUniversity(universityId));
    }

    @GetMapping("/{id}")
    public R<UniversityDorm> detail(@PathVariable Long id) {
        return R.ok(dormService.getById(id));
    }

    @PostMapping
    @RequireRole("ADMIN")
    public R<UniversityDorm> create(@Valid @RequestBody UniversityDorm dorm) {
        dorm.setFacilities(DormService.normalize(dorm.getFacilities()));
        return R.ok("新增成功", dormService.create(dorm));
    }

    @PutMapping("/{id}")
    @RequireRole("ADMIN")
    public R<UniversityDorm> update(@PathVariable Long id, @Valid @RequestBody UniversityDorm dorm) {
        dorm.setFacilities(DormService.normalize(dorm.getFacilities()));
        return R.ok("保存成功", dormService.update(id, dorm));
    }

    @DeleteMapping("/{id}")
    @RequireRole("ADMIN")
    public R<Void> delete(@PathVariable Long id) {
        dormService.delete(id);
        return R.ok("删除成功", null);
    }
}
