package com.campus.community.controller;

import com.campus.community.common.PageResult;
import com.campus.community.common.Result;
import com.campus.community.dto.NoticeDTO;
import com.campus.community.service.NoticeService;
import com.campus.community.vo.NoticeVO;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Tag(name = "通知公告")
@RestController
@RequestMapping("/api/notices")
@RequiredArgsConstructor
public class NoticeController {

    private final NoticeService noticeService;

    @GetMapping
    public Result<PageResult<NoticeVO>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return Result.success(noticeService.list(keyword, page, size));
    }

    @GetMapping("/{id}")
    public Result<NoticeVO> getById(@PathVariable Long id) {
        return Result.success(noticeService.getById(id));
    }

    @PostMapping
    public Result<Void> create(@Valid @RequestBody NoticeDTO dto) {
        noticeService.create(dto);
        return Result.success();
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody NoticeDTO dto) {
        noticeService.update(id, dto);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        noticeService.delete(id);
        return Result.success();
    }

    @PutMapping("/{id}/top")
    public Result<Void> top(@PathVariable Long id, @RequestBody Map<String, Integer> body) {
        noticeService.top(id, body.get("isTop"));
        return Result.success();
    }
}
