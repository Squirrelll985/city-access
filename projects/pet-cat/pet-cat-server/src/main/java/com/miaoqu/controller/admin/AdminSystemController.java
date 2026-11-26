package com.miaoqu.controller.admin;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.miaoqu.common.BizException;
import com.miaoqu.common.Result;
import com.miaoqu.entity.Banner;
import com.miaoqu.entity.Feedback;
import com.miaoqu.entity.Notice;
import com.miaoqu.entity.SysAdmin;
import com.miaoqu.service.BannerService;
import com.miaoqu.service.FeedbackService;
import com.miaoqu.service.NoticeService;
import com.miaoqu.service.SysAdminService;
import com.miaoqu.util.Md5Util;
import com.miaoqu.util.UserContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 后台轮播、公告、留言与账号接口
 */
@RestController
@RequestMapping("/api/admin")
public class AdminSystemController {

    @Autowired
    private BannerService bannerService;

    @Autowired
    private NoticeService noticeService;

    @Autowired
    private FeedbackService feedbackService;

    @Autowired
    private SysAdminService adminService;

    // ==================== 轮播 ====================

    @GetMapping("/banner/list")
    public Result<List<Banner>> bannerList() {
        return Result.success(bannerService.list(Wrappers.<Banner>lambdaQuery()
                .orderByAsc(Banner::getSort)));
    }

    @PostMapping("/banner/save")
    public Result<Void> saveBanner(@RequestBody Banner banner) {
        if (!StringUtils.hasText(banner.getImage())) {
            throw new BizException("请上传轮播图片");
        }
        if (banner.getId() == null) {
            bannerService.save(banner);
        } else {
            bannerService.updateById(banner);
        }
        return Result.success("保存成功", null);
    }

    @DeleteMapping("/banner/{id}")
    public Result<Void> deleteBanner(@PathVariable Long id) {
        bannerService.removeById(id);
        return Result.success("已删除", null);
    }

    // ==================== 公告 ====================

    @GetMapping("/notice/list")
    public Result<List<Notice>> noticeList() {
        return Result.success(noticeService.list(Wrappers.<Notice>lambdaQuery()
                .orderByDesc(Notice::getCreateTime)));
    }

    @PostMapping("/notice/save")
    public Result<Void> saveNotice(@RequestBody Notice notice) {
        if (!StringUtils.hasText(notice.getTitle())) {
            throw new BizException("请填写公告标题");
        }
        if (notice.getId() == null) {
            notice.setCreateTime(LocalDateTime.now());
            noticeService.save(notice);
        } else {
            noticeService.updateById(notice);
        }
        return Result.success("保存成功", null);
    }

    @DeleteMapping("/notice/{id}")
    public Result<Void> deleteNotice(@PathVariable Long id) {
        noticeService.removeById(id);
        return Result.success("已删除", null);
    }

    // ==================== 留言反馈 ====================

    @GetMapping("/feedback/list")
    public Result<List<Feedback>> feedbackList() {
        return Result.success(feedbackService.list(Wrappers.<Feedback>lambdaQuery()
                .orderByDesc(Feedback::getCreateTime)));
    }

    @PutMapping("/feedback/{id}/reply")
    public Result<Void> replyFeedback(@PathVariable Long id, @RequestBody Map<String, String> body) {
        String reply = body.get("reply");
        if (!StringUtils.hasText(reply)) {
            throw new BizException("请填写回复内容");
        }
        Feedback feedback = new Feedback();
        feedback.setId(id);
        feedback.setReply(reply);
        feedback.setStatus(1);
        feedbackService.updateById(feedback);
        return Result.success("回复成功", null);
    }

    // ==================== 管理员账号 ====================

    @GetMapping("/profile")
    public Result<SysAdmin> profile() {
        SysAdmin admin = adminService.getById(UserContext.userId());
        if (admin == null) {
            throw new BizException("账号不存在");
        }
        admin.setPassword(null);
        return Result.success(admin);
    }

    @PutMapping("/profile/password")
    public Result<Void> changePassword(@RequestBody Map<String, String> body) {
        String oldPwd = body.get("oldPassword");
        String newPwd = body.get("newPassword");
        if (!StringUtils.hasText(oldPwd) || !StringUtils.hasText(newPwd)) {
            throw new BizException("请填写原密码和新密码");
        }
        SysAdmin admin = adminService.getById(UserContext.userId());
        if (!admin.getPassword().equals(Md5Util.encrypt(oldPwd))) {
            throw new BizException("原密码不正确");
        }
        SysAdmin update = new SysAdmin();
        update.setId(admin.getId());
        update.setPassword(Md5Util.encrypt(newPwd));
        adminService.updateById(update);
        return Result.success("密码已修改", null);
    }
}
