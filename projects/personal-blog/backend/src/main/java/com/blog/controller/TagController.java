package com.blog.controller;

import com.blog.common.Result;
import com.blog.dto.MetaDtos;
import com.blog.entity.Tag;
import com.blog.service.MetaService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 标签接口。
 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class TagController {

    private final MetaService metaService;

    @GetMapping("/tags")
    public Result<List<MetaDtos.TagVO>> list() {
        return Result.ok(metaService.tags());
    }

    @PostMapping("/admin/tags")
    public Result<Long> create(@RequestBody Tag tag) {
        return Result.ok(metaService.createTag(tag));
    }

    @PutMapping("/admin/tags/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody Tag tag) {
        metaService.updateTag(id, tag);
        return Result.ok();
    }

    @DeleteMapping("/admin/tags/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        metaService.deleteTag(id);
        return Result.ok();
    }
}
