package com.college.share.controller;

import com.college.share.common.ApiResult;
import com.college.share.dto.*;
import com.college.share.service.PostService;
import com.college.share.web.OptionalAuth;
import com.college.share.web.RequestUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/posts")
@RequiredArgsConstructor
@Tag(name = "经验分享", description = "薅羊毛攻略与讨论")
public class PostController {

    private final PostService postService;
    private final OptionalAuth optionalAuth;

    @GetMapping
    public ApiResult<PageResult<PostListItem>> page(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize) {
        return ApiResult.ok(postService.page(keyword, page, pageSize));
    }

    @GetMapping("/{id}")
    @Operation(summary = "帖子详情", description = "可选带 Authorization，返回 likedByMe")
    public ApiResult<PostDetailView> detail(
            @PathVariable long id,
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        Long uid = optionalAuth.userIdFromHeader(authorization).orElse(null);
        return ApiResult.ok(postService.getDetail(id, uid));
    }

    @PostMapping
    public ApiResult<Map<String, Long>> create(HttpServletRequest request,
                                                 @Valid @RequestBody PostSaveRequest req) {
        long uid = RequestUser.requireUserId(request);
        long id = postService.create(uid, req);
        return ApiResult.ok(Map.of("id", id));
    }

    @PutMapping("/{id}")
    public ApiResult<Void> update(HttpServletRequest request, @PathVariable long id,
                                  @Valid @RequestBody PostSaveRequest req) {
        long uid = RequestUser.requireUserId(request);
        postService.update(uid, id, req);
        return ApiResult.ok();
    }

    @DeleteMapping("/{id}")
    public ApiResult<Void> delete(HttpServletRequest request, @PathVariable long id) {
        long uid = RequestUser.requireUserId(request);
        postService.delete(uid, id);
        return ApiResult.ok();
    }

    @PostMapping("/{id}/like")
    public ApiResult<Map<String, Boolean>> like(HttpServletRequest request, @PathVariable long id) {
        long uid = RequestUser.requireUserId(request);
        boolean on = postService.toggleLike(uid, id);
        return ApiResult.ok(Map.of("liked", on));
    }

    @GetMapping("/{id}/comments")
    public ApiResult<List<CommentView>> comments(@PathVariable long id) {
        return ApiResult.ok(postService.listComments(id));
    }

    @PostMapping("/{id}/comments")
    public ApiResult<Map<String, Long>> addComment(HttpServletRequest request, @PathVariable long id,
                                                   @Valid @RequestBody CommentCreateRequest req) {
        long uid = RequestUser.requireUserId(request);
        long cid = postService.addComment(uid, id, req);
        return ApiResult.ok(Map.of("id", cid));
    }
}
