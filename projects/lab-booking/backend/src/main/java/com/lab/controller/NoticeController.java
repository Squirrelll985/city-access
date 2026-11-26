package com.lab.controller;

import com.lab.common.PageResult;
import com.lab.common.Result;
import com.lab.entity.Notice;
import com.lab.service.NoticeService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 通知接口
 */
@RestController
@RequestMapping("/api/notices")
@RequiredArgsConstructor
public class NoticeController {

    private final NoticeService noticeService;

    /** 我的通知分页 */
    @GetMapping
    public Result<PageResult<Notice>> page(@RequestParam(defaultValue = "1") long page,
                                           @RequestParam(defaultValue = "10") long size) {
        return Result.success(noticeService.page(page, size));
    }

    /** 未读数量 */
    @GetMapping("/unread-count")
    public Result<Long> unreadCount() {
        return Result.success(noticeService.unreadCount());
    }

    /** 单条标记已读 */
    @PutMapping("/{id}/read")
    public Result<Void> read(@PathVariable Long id) {
        noticeService.read(id);
        return Result.success();
    }

    /** 全部标记已读 */
    @PutMapping("/read-all")
    public Result<Void> readAll() {
        noticeService.readAll();
        return Result.success();
    }
}
