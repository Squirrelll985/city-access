package com.campus.lostfound.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.lostfound.common.BusinessException;
import com.campus.lostfound.common.Result;
import com.campus.lostfound.common.UserContext;
import com.campus.lostfound.entity.Notice;
import com.campus.lostfound.service.NoticeService;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.time.LocalDateTime;

/**
 * 公告管理
 */
@RestController
@RequestMapping("/api/notice")
public class NoticeController {

    @Resource
    private NoticeService noticeService;

    /**
     * 公告列表
     */
    @GetMapping
    public Result list(@RequestParam(defaultValue = "1") Integer page,
                       @RequestParam(defaultValue = "10") Integer size,
                       String keyword) {
        LambdaQueryWrapper<Notice> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(Notice::getTitle, keyword).or().like(Notice::getContent, keyword));
        }
        wrapper.orderByDesc(Notice::getCreateTime);
        IPage<Notice> result = noticeService.page(new Page<>(page, size), wrapper);
        return Result.ok(result);
    }

    /**
     * 公告详情
     */
    @GetMapping("/{id}")
    public Result detail(@PathVariable Long id) {
        Notice notice = noticeService.getById(id);
        if (notice == null) {
            return Result.error("公告不存在");
        }
        return Result.ok(notice);
    }

    /**
     * 发布公告（管理员）
     */
    @PostMapping
    public Result save(@RequestBody Notice notice) {
        requireAdmin();
        if (!StringUtils.hasText(notice.getTitle())) {
            return Result.error("公告标题不能为空");
        }
        notice.setNoticeId(null);
        notice.setPublisherId(UserContext.getUserId());
        notice.setCreateTime(LocalDateTime.now());
        noticeService.save(notice);
        return Result.ok("公告发布成功");
    }

    /**
     * 修改公告（管理员）
     */
    @PutMapping("/{id}")
    public Result update(@PathVariable Long id, @RequestBody Notice notice) {
        requireAdmin();
        Notice db = noticeService.getById(id);
        if (db == null) {
            return Result.error("公告不存在");
        }
        notice.setNoticeId(id);
        notice.setPublisherId(db.getPublisherId());
        notice.setCreateTime(db.getCreateTime());
        noticeService.updateById(notice);
        return Result.ok("修改成功");
    }

    /**
     * 删除公告（管理员）
     */
    @DeleteMapping("/{id}")
    public Result delete(@PathVariable Long id) {
        requireAdmin();
        if (noticeService.getById(id) == null) {
            return Result.error("公告不存在");
        }
        noticeService.removeById(id);
        return Result.ok("删除成功");
    }

    private void requireAdmin() {
        if (!UserContext.isAdmin()) {
            throw new BusinessException("只有管理员可以操作公告");
        }
    }
}
