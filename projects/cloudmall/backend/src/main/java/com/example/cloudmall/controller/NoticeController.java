package com.example.cloudmall.controller;

import com.example.cloudmall.common.Result;
import com.example.cloudmall.entity.Notice;
import com.example.cloudmall.service.NoticeService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class NoticeController {

    private final NoticeService noticeService;

    @GetMapping("/notices")
    public Result<List<Notice>> listActive() {
        return Result.ok(noticeService.listActive());
    }

    @GetMapping("/admin/notices")
    public Result<List<Notice>> listAll() {
        return Result.ok(noticeService.listAll());
    }

    @PostMapping("/admin/notices")
    public Result<Void> save(@RequestBody Notice notice) {
        noticeService.save(notice);
        return Result.ok();
    }

    @PutMapping("/admin/notices/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody Notice notice) {
        notice.setId(id);
        noticeService.update(notice);
        return Result.ok();
    }

    @DeleteMapping("/admin/notices/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        noticeService.delete(id);
        return Result.ok();
    }
}
