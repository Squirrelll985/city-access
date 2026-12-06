package com.campus.community.controller;

import com.campus.community.common.PageResult;
import com.campus.community.common.Result;
import com.campus.community.dto.AuditDTO;
import com.campus.community.dto.SuggestionDTO;
import com.campus.community.service.SuggestionService;
import com.campus.community.vo.SuggestionVO;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Tag(name = "建议反馈")
@RestController
@RequestMapping("/api/suggestions")
@RequiredArgsConstructor
public class SuggestionController {

    private final SuggestionService suggestionService;

    @GetMapping
    public Result<PageResult<SuggestionVO>> list(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return Result.success(suggestionService.list(status, category, keyword, page, size));
    }

    @GetMapping("/{id}")
    public Result<SuggestionVO> getById(@PathVariable Long id) {
        return Result.success(suggestionService.getById(id));
    }

    @PostMapping
    public Result<Void> create(@Valid @RequestBody SuggestionDTO dto) {
        suggestionService.create(dto);
        return Result.success();
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody SuggestionDTO dto) {
        suggestionService.update(id, dto);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        suggestionService.delete(id);
        return Result.success();
    }

    @PutMapping("/{id}/audit")
    public Result<Void> audit(@PathVariable Long id, @RequestBody AuditDTO dto) {
        suggestionService.audit(id, dto);
        return Result.success();
    }

    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestBody Map<String, String> body) {
        suggestionService.updateStatus(id, body.get("status"), body.get("remark"));
        return Result.success();
    }

    @GetMapping("/my")
    public Result<PageResult<SuggestionVO>> my(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return Result.success(suggestionService.mySuggestions(page, size));
    }
}
