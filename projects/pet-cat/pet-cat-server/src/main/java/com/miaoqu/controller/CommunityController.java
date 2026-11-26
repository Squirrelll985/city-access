package com.miaoqu.controller;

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
import com.miaoqu.util.UserContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 猫咪社区接口：动态浏览、发布、点赞、评论
 */
@RestController
@RequestMapping("/api/post")
public class CommunityController {

    @Autowired
    private CommunityPostService postService;

    @Autowired
    private PostCommentService commentService;

    @Autowired
    private PostLikeService likeService;

    @Autowired
    private SysUserService userService;

    /**
     * 动态列表
     */
    @GetMapping("/list")
    public Result<PageResult<CommunityPost>> list(@RequestParam(defaultValue = "1") long page,
                                                  @RequestParam(defaultValue = "6") long size,
                                                  @RequestParam(required = false) Long userId) {
        LambdaQueryWrapper<CommunityPost> qw = Wrappers.<CommunityPost>lambdaQuery()
                .eq(CommunityPost::getStatus, 1)
                .orderByDesc(CommunityPost::getCreateTime);
        if (userId != null) {
            qw.eq(CommunityPost::getUserId, userId);
        }
        Page<CommunityPost> p = postService.page(new Page<>(page, size), qw);
        fillUser(p.getRecords());
        return Result.success(PageResult.of(p.getTotal(), p.getRecords(), page, size));
    }

    /**
     * 动态详情，同时返回评论
     */
    @GetMapping("/detail/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        CommunityPost post = postService.getById(id);
        if (post == null) {
            throw new BizException("动态不存在或已被删除");
        }
        postService.update(Wrappers.<CommunityPost>lambdaUpdate()
                .eq(CommunityPost::getId, id)
                .setSql("view_count = view_count + 1"));
        fillUser(java.util.Collections.singletonList(post));
        List<PostComment> comments = commentService.list(Wrappers.<PostComment>lambdaQuery()
                .eq(PostComment::getPostId, id).orderByAsc(PostComment::getCreateTime));
        fillCommentUser(comments);
        Map<String, Object> data = new HashMap<>(4);
        data.put("post", post);
        data.put("comments", comments);
        return Result.success(data);
    }

    /**
     * 发布动态
     */
    @PostMapping("/add")
    public Result<Void> add(@RequestBody CommunityPost post) {
        if (!StringUtils.hasText(post.getContent())) {
            throw new BizException("说点什么再发布吧");
        }
        post.setId(null);
        post.setUserId(UserContext.userId());
        post.setLikeCount(0);
        post.setCommentCount(0);
        post.setViewCount(0);
        post.setStatus(1);
        post.setCreateTime(LocalDateTime.now());
        postService.save(post);
        return Result.success("发布成功", null);
    }

    /**
     * 我的动态
     */
    @GetMapping("/my")
    public Result<PageResult<CommunityPost>> my(@RequestParam(defaultValue = "1") long page,
                                                @RequestParam(defaultValue = "10") long size) {
        Page<CommunityPost> p = postService.page(new Page<>(page, size),
                Wrappers.<CommunityPost>lambdaQuery()
                        .eq(CommunityPost::getUserId, UserContext.userId())
                        .orderByDesc(CommunityPost::getCreateTime));
        fillUser(p.getRecords());
        return Result.success(PageResult.of(p.getTotal(), p.getRecords(), page, size));
    }

    /**
     * 删除自己的动态
     */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        CommunityPost post = postService.getById(id);
        if (post == null) {
            throw new BizException("动态不存在");
        }
        if (!Objects.equals(post.getUserId(), UserContext.userId())) {
            throw new BizException("只能删除自己发布的动态");
        }
        postService.removeById(id);
        commentService.remove(Wrappers.<PostComment>lambdaQuery().eq(PostComment::getPostId, id));
        likeService.remove(Wrappers.<PostLike>lambdaQuery().eq(PostLike::getPostId, id));
        return Result.success("已删除", null);
    }

    /**
     * 点赞与取消点赞
     */
    @PostMapping("/like/{id}")
    public Result<Map<String, Object>> like(@PathVariable Long id) {
        Long userId = UserContext.userId();
        CommunityPost post = postService.getById(id);
        if (post == null) {
            throw new BizException("动态不存在");
        }
        PostLike exist = likeService.getOne(Wrappers.<PostLike>lambdaQuery()
                .eq(PostLike::getPostId, id).eq(PostLike::getUserId, userId));
        boolean liked;
        if (exist == null) {
            PostLike like = new PostLike();
            like.setPostId(id);
            like.setUserId(userId);
            like.setCreateTime(LocalDateTime.now());
            likeService.save(like);
            liked = true;
        } else {
            likeService.removeById(exist.getId());
            liked = false;
        }
        long count = likeService.count(Wrappers.<PostLike>lambdaQuery().eq(PostLike::getPostId, id));
        postService.update(Wrappers.<CommunityPost>lambdaUpdate()
                .eq(CommunityPost::getId, id).set(CommunityPost::getLikeCount, (int) count));
        Map<String, Object> data = new HashMap<>(4);
        data.put("liked", liked);
        data.put("likeCount", count);
        return Result.success(data);
    }

    /**
     * 发表评论
     */
    @PostMapping("/comment")
    public Result<Void> comment(@RequestBody Map<String, Object> body) {
        Object postId = body.get("postId");
        Object content = body.get("content");
        if (postId == null || content == null || !StringUtils.hasText(content.toString())) {
            throw new BizException("评论内容不能为空");
        }
        Long pid = Long.valueOf(postId.toString());
        CommunityPost post = postService.getById(pid);
        if (post == null) {
            throw new BizException("动态不存在");
        }
        PostComment comment = new PostComment();
        comment.setPostId(pid);
        comment.setUserId(UserContext.userId());
        comment.setContent(content.toString().trim());
        comment.setCreateTime(LocalDateTime.now());
        commentService.save(comment);
        long count = commentService.count(Wrappers.<PostComment>lambdaQuery().eq(PostComment::getPostId, pid));
        postService.update(Wrappers.<CommunityPost>lambdaUpdate()
                .eq(CommunityPost::getId, pid).set(CommunityPost::getCommentCount, (int) count));
        return Result.success("评论成功", null);
    }

    private void fillUser(List<CommunityPost> posts) {
        if (posts == null || posts.isEmpty()) {
            return;
        }
        List<Long> ids = posts.stream().map(CommunityPost::getUserId).distinct().collect(Collectors.toList());
        Map<Long, SysUser> map = userService.listByIds(ids).stream()
                .collect(Collectors.toMap(SysUser::getId, u -> u, (a, b) -> a));
        posts.forEach(p -> {
            SysUser u = map.get(p.getUserId());
            if (u != null) {
                p.setNickname(u.getNickname());
                p.setAvatar(u.getAvatar());
            }
            p.setImageList(split(p.getImages()));
        });
    }

    private void fillCommentUser(List<PostComment> comments) {
        if (comments == null || comments.isEmpty()) {
            return;
        }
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

    static List<String> split(String images) {
        List<String> list = new ArrayList<>();
        if (!StringUtils.hasText(images)) {
            return list;
        }
        for (String s : images.split(",")) {
            if (StringUtils.hasText(s)) {
                list.add(s.trim());
            }
        }
        return list;
    }
}
