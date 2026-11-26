package com.miaoqu.controller.admin;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.miaoqu.common.BizException;
import com.miaoqu.common.PageResult;
import com.miaoqu.common.Result;
import com.miaoqu.entity.CommunityPost;
import com.miaoqu.entity.PostComment;
import com.miaoqu.entity.PostLike;
import com.miaoqu.entity.SysUser;
import com.miaoqu.service.CommunityPostService;
import com.miaoqu.service.PostCommentService;
import com.miaoqu.service.PostLikeService;
import com.miaoqu.service.SysUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 后台社区与用户管理接口
 */
@RestController
@RequestMapping("/api/admin")
public class AdminCommunityController {

    @Autowired
    private CommunityPostService postService;

    @Autowired
    private PostCommentService commentService;

    @Autowired
    private PostLikeService likeService;

    @Autowired
    private SysUserService userService;

    // ==================== 社区动态 ====================

    @GetMapping("/post/list")
    public Result<PageResult<CommunityPost>> postList(@RequestParam(defaultValue = "1") long page,
                                                      @RequestParam(defaultValue = "8") long size,
                                                      @RequestParam(required = false) Integer status,
                                                      @RequestParam(required = false) String keyword) {
        LambdaQueryWrapper<CommunityPost> qw = Wrappers.<CommunityPost>lambdaQuery()
                .orderByDesc(CommunityPost::getCreateTime);
        if (status != null) {
            qw.eq(CommunityPost::getStatus, status);
        }
        if (StringUtils.hasText(keyword)) {
            qw.like(CommunityPost::getContent, keyword);
        }
        Page<CommunityPost> p = postService.page(new Page<>(page, size), qw);
        List<CommunityPost> records = p.getRecords();
        if (!records.isEmpty()) {
            List<Long> ids = records.stream().map(CommunityPost::getUserId).distinct().collect(Collectors.toList());
            Map<Long, SysUser> map = userService.listByIds(ids).stream()
                    .collect(Collectors.toMap(SysUser::getId, u -> u, (a, b) -> a));
            records.forEach(r -> {
                SysUser u = map.get(r.getUserId());
                if (u != null) {
                    r.setNickname(u.getNickname());
                    r.setAvatar(u.getAvatar());
                }
                List<String> images = new ArrayList<>();
                if (StringUtils.hasText(r.getImages())) {
                    for (String s : r.getImages().split(",")) {
                        if (StringUtils.hasText(s)) {
                            images.add(s.trim());
                        }
                    }
                }
                r.setImageList(images);
            });
        }
        return Result.success(PageResult.of(p.getTotal(), records, page, size));
    }

    /**
     * 修改动态状态：1 发布，2 屏蔽
     */
    @PutMapping("/post/{id}/status")
    public Result<Void> postStatus(@PathVariable Long id, @RequestParam Integer status) {
        CommunityPost post = new CommunityPost();
        post.setId(id);
        post.setStatus(status);
        postService.updateById(post);
        return Result.success(status == 2 ? "已屏蔽该动态" : "已恢复显示", null);
    }

    @DeleteMapping("/post/{id}")
    public Result<Void> deletePost(@PathVariable Long id) {
        postService.removeById(id);
        commentService.remove(Wrappers.<PostComment>lambdaQuery().eq(PostComment::getPostId, id));
        likeService.remove(Wrappers.<PostLike>lambdaQuery().eq(PostLike::getPostId, id));
        return Result.success("已删除", null);
    }

    /**
     * 动态下的评论
     */
    @GetMapping("/post/{id}/comments")
    public Result<List<PostComment>> postComments(@PathVariable Long id) {
        List<PostComment> comments = commentService.list(Wrappers.<PostComment>lambdaQuery()
                .eq(PostComment::getPostId, id).orderByAsc(PostComment::getCreateTime));
        if (!comments.isEmpty()) {
            List<Long> ids = comments.stream().map(PostComment::getUserId).distinct().collect(Collectors.toList());
            Map<Long, SysUser> map = userService.listByIds(ids).stream()
                    .collect(Collectors.toMap(SysUser::getId, u -> u, (a, b) -> a));
            comments.forEach(c -> {
                SysUser u = map.get(c.getUserId());
                if (u != null) {
                    c.setNickname(u.getNickname());
                    c.setAvatar(u.getAvatar());
                }
            });
        }
        return Result.success(comments);
    }

    @DeleteMapping("/comment/{id}")
    public Result<Void> deleteComment(@PathVariable Long id) {
        PostComment comment = commentService.getById(id);
        if (comment == null) {
            throw new BizException("评论不存在");
        }
        commentService.removeById(id);
        long count = commentService.count(Wrappers.<PostComment>lambdaQuery()
                .eq(PostComment::getPostId, comment.getPostId()));
        CommunityPost post = new CommunityPost();
        post.setId(comment.getPostId());
        post.setCommentCount((int) count);
        postService.updateById(post);
        return Result.success("已删除", null);
    }

    // ==================== 用户 ====================

    @GetMapping("/user/list")
    public Result<PageResult<SysUser>> userList(@RequestParam(defaultValue = "1") long page,
                                                @RequestParam(defaultValue = "8") long size,
                                                @RequestParam(required = false) String keyword,
                                                @RequestParam(required = false) Integer status) {
        LambdaQueryWrapper<SysUser> qw = Wrappers.<SysUser>lambdaQuery()
                .orderByDesc(SysUser::getCreateTime);
        if (StringUtils.hasText(keyword)) {
            qw.and(w -> w.like(SysUser::getUsername, keyword)
                    .or().like(SysUser::getNickname, keyword)
                    .or().like(SysUser::getPhone, keyword));
        }
        if (status != null) {
            qw.eq(SysUser::getStatus, status);
        }
        Page<SysUser> p = userService.page(new Page<>(page, size), qw);
        p.getRecords().forEach(u -> u.setPassword(null));
        return Result.success(PageResult.of(p.getTotal(), p.getRecords(), page, size));
    }

    /**
     * 启用或禁用用户
     */
    @PutMapping("/user/{id}/status")
    public Result<Void> userStatus(@PathVariable Long id, @RequestParam Integer status) {
        SysUser user = new SysUser();
        user.setId(id);
        user.setStatus(status);
        userService.updateById(user);
        return Result.success(status == 1 ? "已启用该用户" : "已禁用该用户", null);
    }
}
