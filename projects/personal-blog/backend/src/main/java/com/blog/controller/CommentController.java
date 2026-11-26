package com.blog.controller;

import com.blog.common.PageResult;
import com.blog.common.Result;
import com.blog.dto.CommentDtos;
import com.blog.security.LoginUser;
import com.blog.service.CommentService;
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
 * 评论接口。
 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class CommentController {

    private final CommentService commentService;

    @GetMapping("/articles/{articleId}/comments")
    public Result<List<CommentDtos.CommentVO>> list(@PathVariable Long articleId) {
        return Result.ok(commentService.listByArticle(articleId));
    }

    @PostMapping("/comments")
    public Result<CommentDtos.CommentVO> add(@Valid @RequestBody CommentDtos.CommentRequest request,
                                             @AuthenticationPrincipal LoginUser loginUser,
                                             HttpServletRequest httpRequest) {
        return Result.ok(commentService.add(request, loginUser.getUserId(), WebUtils.getIp(httpRequest)));
    }

    @GetMapping("/admin/comments")
    public Result<PageResult<CommentDtos.CommentAdminVO>> adminList(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String keyword) {
        long limit = Math.min(Math.max(size, 1), 50);
        return Result.ok(commentService.pageAdmin(Math.max(page, 1), limit, status, keyword));
    }

    @PutMapping("/admin/comments/{id}/audit")
    public Result<Void> audit(@PathVariable Long id,
                              @Valid @RequestBody CommentDtos.AuditRequest request) {
        commentService.audit(id, request.getStatus());
        return Result.ok();
    }

    @DeleteMapping("/admin/comments/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        commentService.delete(id);
        return Result.ok();
    }
}
