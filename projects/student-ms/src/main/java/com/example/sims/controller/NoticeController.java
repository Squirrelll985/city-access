package com.example.sims.controller;

import com.example.sims.common.PageResult;
import com.example.sims.common.Result;
import com.example.sims.entity.Notice;
import com.example.sims.entity.SysUser;
import com.example.sims.service.NoticeService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 通知公告接口
 * <p>
 * /api/notices 为管理员和学生都能访问的查询接口，
 * /api/admin/notices 为管理员专属的维护接口（由登录拦截器校验角色）。
 */
@RestController
public class NoticeController {

    private final NoticeService noticeService;

    public NoticeController(NoticeService noticeService) {
        this.noticeService = noticeService;
    }

    /** 登录用户查看已发布的公告 */
    @GetMapping("/api/notices")
    public Result<PageResult<Notice>> listForUser(@RequestParam(required = false) String keyword,
                                                  @RequestParam(defaultValue = "1") int page,
                                                  @RequestParam(defaultValue = "10") int size) {
        return Result.ok(noticeService.page(keyword, 1, page, size));
    }

    /** 查看公告详情 */
    @GetMapping("/api/notices/{id}")
    public Result<Notice> detailForUser(@PathVariable Integer id) {
        return Result.ok(noticeService.getById(id));
    }

    /** 首页最新公告 */
    @GetMapping("/api/notices/latest")
    public Result<List<Notice>> latest(@RequestParam(defaultValue = "5") int limit) {
        return Result.ok(noticeService.latest(limit));
    }

    /** 管理员：公告列表（含草稿） */
    @GetMapping("/api/admin/notices")
    public Result<PageResult<Notice>> list(@RequestParam(required = false) String keyword,
                                           @RequestParam(required = false) Integer status,
                                           @RequestParam(defaultValue = "1") int page,
                                           @RequestParam(defaultValue = "10") int size) {
        return Result.ok(noticeService.page(keyword, status, page, size));
    }

    @GetMapping("/api/admin/notices/{id}")
    public Result<Notice> detail(@PathVariable Integer id) {
        return Result.ok(noticeService.getById(id));
    }

    /** 管理员：发布公告 */
    @PostMapping("/api/admin/notices")
    public Result<Void> create(@Valid @RequestBody Notice notice, HttpSession session) {
        SysUser user = (SysUser) session.getAttribute("loginUser");
        noticeService.create(notice, user.getRealName());
        return Result.ok("公告发布成功", null);
    }

    @PutMapping("/api/admin/notices/{id}")
    public Result<Void> update(@PathVariable Integer id, @Valid @RequestBody Notice notice) {
        notice.setId(id);
        noticeService.update(notice);
        return Result.ok("公告修改成功", null);
    }

    @DeleteMapping("/api/admin/notices/{id}")
    public Result<Void> delete(@PathVariable Integer id) {
        noticeService.delete(id);
        return Result.ok("公告删除成功", null);
    }
}
