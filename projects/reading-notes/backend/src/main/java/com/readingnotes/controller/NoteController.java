package com.readingnotes.controller;

import com.readingnotes.common.PageResult;
import com.readingnotes.common.Result;
import com.readingnotes.common.UserContext;
import com.readingnotes.dto.FavoriteResult;
import com.readingnotes.dto.LikeResult;
import com.readingnotes.dto.NoteQuery;
import com.readingnotes.dto.NoteRequest;
import com.readingnotes.entity.Note;
import com.readingnotes.security.LoginRequired;
import com.readingnotes.service.NoteService;
import com.readingnotes.vo.CategoryStat;
import jakarta.validation.Valid;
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

@RestController
@RequestMapping("/api/notes")
public class NoteController {

    private final NoteService noteService;

    public NoteController(NoteService noteService) {
        this.noteService = noteService;
    }

    @GetMapping
    public Result<PageResult<Note>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String category,
            @RequestParam(defaultValue = "latest") String sort,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Long userId) {
        NoteQuery query = new NoteQuery();
        query.setKeyword(keyword);
        query.setCategory(category);
        query.setSort(sort);
        query.setPage(page);
        query.setSize(size);
        query.setUserId(userId);
        query.setCurrentUserId(UserContext.getUserId());
        return Result.ok(noteService.list(query));
    }

    @GetMapping("/mine")
    @LoginRequired
    public Result<PageResult<Note>> mine(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String category,
            @RequestParam(defaultValue = "latest") String sort,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        Long userId = UserContext.requireUserId();
        NoteQuery query = new NoteQuery();
        query.setKeyword(keyword);
        query.setCategory(category);
        query.setSort(sort);
        query.setPage(page);
        query.setSize(size);
        query.setUserId(userId);
        query.setCurrentUserId(userId);
        query.setIncludePrivate(true);
        return Result.ok(noteService.list(query));
    }

    @GetMapping("/favorites")
    @LoginRequired
    public Result<PageResult<Note>> favorites(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return Result.ok(noteService.favorites(UserContext.requireUserId(), page, size));
    }

    @GetMapping("/hot")
    public Result<List<Note>> hot(@RequestParam(defaultValue = "5") int limit) {
        return Result.ok(noteService.hot(UserContext.getUserId(), limit));
    }

    @GetMapping("/categories")
    public Result<List<CategoryStat>> categories() {
        return Result.ok(noteService.categories());
    }

    @GetMapping("/{id}")
    public Result<Note> detail(@PathVariable Long id) {
        return Result.ok(noteService.detail(id, UserContext.getUserId()));
    }

    @PostMapping
    @LoginRequired
    public Result<Note> create(@Valid @RequestBody NoteRequest request) {
        return Result.ok(noteService.create(UserContext.requireUserId(), request));
    }

    @PutMapping("/{id}")
    @LoginRequired
    public Result<Note> update(@PathVariable Long id, @Valid @RequestBody NoteRequest request) {
        return Result.ok(noteService.update(id, UserContext.requireUserId(), request));
    }

    @DeleteMapping("/{id}")
    @LoginRequired
    public Result<Void> delete(@PathVariable Long id) {
        noteService.delete(id, UserContext.requireUserId());
        return Result.ok();
    }

    @PostMapping("/{id}/like")
    @LoginRequired
    public Result<LikeResult> like(@PathVariable Long id) {
        return Result.ok(noteService.toggleLike(id, UserContext.requireUserId()));
    }

    @PostMapping("/{id}/favorite")
    @LoginRequired
    public Result<FavoriteResult> favorite(@PathVariable Long id) {
        return Result.ok(noteService.toggleFavorite(id, UserContext.requireUserId()));
    }
}
