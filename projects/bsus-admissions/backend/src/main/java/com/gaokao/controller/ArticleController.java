package com.gaokao.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.gaokao.common.R;
import com.gaokao.entity.Article;
import com.gaokao.security.RequireRole;
import com.gaokao.service.ArticleService;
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
 * 政策 / 就业 / 反诈资讯
 */
@RestController
@RequestMapping("/api/article")
@RequiredArgsConstructor
public class ArticleController {

    private final ArticleService articleService;

    @GetMapping("/page")
    public R<IPage<Article>> page(@RequestParam(defaultValue = "1") long current,
                                  @RequestParam(defaultValue = "10") long size,
                                  @RequestParam(required = false) String category,
                                  @RequestParam(required = false) String province,
                                  @RequestParam(required = false) String keyword,
                                  @RequestParam(required = false) Integer status) {
        return R.ok(articleService.page(current, size, category, province, keyword, status));
    }

    @GetMapping("/latest")
    public R<List<Article>> latest(@RequestParam(defaultValue = "5") int limit,
                                   @RequestParam(required = false) String category) {
        return R.ok(articleService.latest(limit, category));
    }

    @GetMapping("/{id}")
    public R<Article> detail(@PathVariable Long id) {
        return R.ok(articleService.detail(id));
    }

    @PostMapping
    @RequireRole("ADMIN")
    public R<Article> create(@Valid @RequestBody Article article) {
        return R.ok("发布成功", articleService.create(article));
    }

    @PutMapping("/{id}")
    @RequireRole("ADMIN")
    public R<Article> update(@PathVariable Long id, @Valid @RequestBody Article article) {
        return R.ok("保存成功", articleService.update(id, article));
    }

    @DeleteMapping("/{id}")
    @RequireRole("ADMIN")
    public R<Void> delete(@PathVariable Long id) {
        articleService.delete(id);
        return R.ok("删除成功", null);
    }
}
