package com.blog.controller;

import com.blog.common.PageResult;
import com.blog.common.Result;
import com.blog.dto.ArticleDtos;
import com.blog.security.LoginUser;
import com.blog.service.ArticleService;
import com.blog.util.WebUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;
import java.util.List;

/**
 * 文章接口：前台查询与后台管理。
 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class ArticleController {

    private final ArticleService articleService;

    // ------------------------------------------------------------ 前台

    @GetMapping("/articles")
    public Result<PageResult<ArticleDtos.ArticleListVO>> list(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Long tagId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month) {
        long limit = Math.min(Math.max(size, 1), 50);
        return Result.ok(articleService.pagePublic(Math.max(page, 1), limit,
                categoryId, tagId, keyword, year, month));
    }

    @GetMapping("/articles/{id}")
    public Result<ArticleDtos.ArticleDetailVO> detail(@PathVariable Long id,
                                                      HttpServletRequest request,
                                                      @AuthenticationPrincipal LoginUser loginUser) {
        Long userId = loginUser == null ? null : loginUser.getUserId();
        return Result.ok(articleService.detail(id, false, userId, WebUtils.getIp(request),
                request.getHeader("User-Agent"), request.getHeader("Referer")));
    }

    @GetMapping("/articles/hot")
    public Result<List<ArticleDtos.HotArticleVO>> hot(@RequestParam(defaultValue = "5") int limit) {
        return Result.ok(articleService.hot(limit));
    }

    @GetMapping("/articles/archives")
    public Result<List<ArticleDtos.ArchiveItem>> archives() {
        return Result.ok(articleService.archives());
    }

    @PostMapping("/articles/{id}/like")
    public Result<Integer> like(@PathVariable Long id) {
        return Result.ok(articleService.like(id));
    }

    // ------------------------------------------------------------ 后台

    @GetMapping("/admin/articles")
    public Result<PageResult<ArticleDtos.ArticleListVO>> adminList(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Long tagId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status) {
        long limit = Math.min(Math.max(size, 1), 50);
        return Result.ok(articleService.pageAdmin(Math.max(page, 1), limit,
                categoryId, tagId, keyword, status));
    }

    @PostMapping("/admin/articles")
    public Result<Long> create(@Valid @RequestBody ArticleDtos.ArticleRequest request,
                               @AuthenticationPrincipal LoginUser loginUser) {
        return Result.ok(articleService.create(request, loginUser.getUserId()));
    }

    @PutMapping("/admin/articles/{id}")
    public Result<Void> update(@PathVariable Long id,
                               @Valid @RequestBody ArticleDtos.ArticleRequest request) {
        articleService.update(id, request);
        return Result.ok();
    }

    @DeleteMapping("/admin/articles/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        articleService.delete(id);
        return Result.ok();
    }

    @PutMapping("/admin/articles/{id}/status")
    public Result<Void> changeStatus(@PathVariable Long id, @RequestParam Integer status) {
        articleService.changeStatus(id, status);
        return Result.ok();
    }

    @PutMapping("/admin/articles/{id}/top")
    public Result<Void> changeTop(@PathVariable Long id, @RequestParam Integer isTop) {
        articleService.changeTop(id, isTop);
        return Result.ok();
    }
}
