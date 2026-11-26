package com.readingnotes.controller;

import com.readingnotes.common.PageResult;
import com.readingnotes.common.Result;
import com.readingnotes.common.UserContext;
import com.readingnotes.dto.CommentRequest;
import com.readingnotes.entity.Comment;
import com.readingnotes.security.LoginRequired;
import com.readingnotes.service.CommentService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class CommentController {

    private final CommentService commentService;

    public CommentController(CommentService commentService) {
        this.commentService = commentService;
    }

    @GetMapping("/notes/{noteId}/comments")
    public Result<PageResult<Comment>> list(
            @PathVariable Long noteId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return Result.ok(commentService.list(noteId, UserContext.getUserId(), page, size));
    }

    @PostMapping("/notes/{noteId}/comments")
    @LoginRequired
    public Result<Comment> add(@PathVariable Long noteId, @Valid @RequestBody CommentRequest request) {
        return Result.ok(commentService.add(noteId, UserContext.requireUserId(), request));
    }

    @DeleteMapping("/comments/{id}")
    @LoginRequired
    public Result<Void> delete(@PathVariable Long id) {
        commentService.delete(id, UserContext.requireUserId());
        return Result.ok();
    }
}
