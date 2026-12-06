package com.campus.community.controller;

import com.campus.community.common.PageResult;
import com.campus.community.common.Result;
import com.campus.community.dto.PostDTO;
import com.campus.community.entity.ForumCategory;
import com.campus.community.service.PostService;
import com.campus.community.vo.PostVO;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Tag(name = "论坛帖子")
@RestController
@RequestMapping("/api/posts")
@RequiredArgsConstructor
public class PostController {

    private final PostService postService;

    @GetMapping
    public Result<PageResult<PostVO>> list(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String tag,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return Result.success(postService.list(categoryId, keyword, tag, page, size));
    }

    @GetMapping("/{id}")
    public Result<PostVO> getById(@PathVariable Long id) {
        return Result.success(postService.getById(id));
    }

    @PostMapping
    public Result<Void> create(@Valid @RequestBody PostDTO dto) {
        postService.create(dto);
        return Result.success();
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody PostDTO dto) {
        postService.update(id, dto);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        postService.delete(id);
        return Result.success();
    }

    @PostMapping("/{id}/like")
    public Result<Void> like(@PathVariable Long id) {
        postService.like(id);
        return Result.success();
    }

    @PostMapping("/{id}/favorite")
    public Result<Void> favorite(@PathVariable Long id) {
        postService.favorite(id);
        return Result.success();
    }

    @PostMapping("/{id}/top")
    public Result<Void> top(@PathVariable Long id, @RequestBody Map<String, Integer> body) {
        postService.top(id, body.get("isTop"));
        return Result.success();
    }

    @PostMapping("/{id}/hide")
    public Result<Void> hide(@PathVariable Long id, @RequestBody Map<String, Integer> body) {
        postService.hide(id, body.get("isHidden"));
        return Result.success();
    }

    @GetMapping("/hot")
    public Result<List<PostVO>> hot(@RequestParam(defaultValue = "10") int limit) {
        return Result.success(postService.hotPosts(limit));
    }

    @GetMapping("/my")
    public Result<PageResult<PostVO>> myPosts(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return Result.success(postService.myPosts(page, size));
    }

    @GetMapping("/favorites")
    public Result<PageResult<PostVO>> favorites(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return Result.success(postService.myFavorites(page, size));
    }

    @GetMapping("/categories")
    public Result<List<ForumCategory>> categories() {
        return Result.success(postService.categories());
    }
}
