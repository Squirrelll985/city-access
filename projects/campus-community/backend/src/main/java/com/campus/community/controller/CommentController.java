package com.campus.community.controller;

import com.campus.community.common.Result;
import com.campus.community.dto.CommentDTO;
import com.campus.community.service.CommentService;
import com.campus.community.vo.CommentVO;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "评论管理")
@RestController
@RequiredArgsConstructor
public class CommentController {

    private final CommentService commentService;

    @GetMapping("/api/posts/{postId}/comments")
    public Result<List<CommentVO>> list(@PathVariable Long postId) {
        return Result.success(commentService.listByPostId(postId));
    }

    @PostMapping("/api/posts/{postId}/comments")
    public Result<Void> create(@PathVariable Long postId, @Valid @RequestBody CommentDTO dto) {
        commentService.create(postId, dto);
        return Result.success();
    }

    @DeleteMapping("/api/comments/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        commentService.delete(id);
        return Result.success();
    }

    @GetMapping("/api/comments/my")
    public Result<List<CommentVO>> myComments() {
        return Result.success(commentService.myComments());
    }
}
