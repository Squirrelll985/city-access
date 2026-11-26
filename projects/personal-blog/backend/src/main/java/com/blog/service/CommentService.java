package com.blog.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.blog.common.BusinessException;
import com.blog.common.PageResult;
import com.blog.dto.CommentDtos;
import com.blog.entity.Article;
import com.blog.entity.Comment;
import com.blog.entity.User;
import com.blog.mapper.ArticleMapper;
import com.blog.mapper.CommentMapper;
import com.blog.mapper.UserMapper;
import com.blog.util.CacheService;
import com.blog.util.SensitiveWordFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.HtmlUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 评论业务：发表、审核、按文章装配两级评论树。
 */
@Service
@RequiredArgsConstructor
public class CommentService {

    private final CommentMapper commentMapper;

    private final UserMapper userMapper;

    private final ArticleMapper articleMapper;

    private final CacheService cacheService;

    private final SensitiveWordFilter sensitiveWordFilter;

    @Value("${blog.comment.rate-limit-seconds:60}")
    private long rateLimitSeconds;

    @Value("${blog.comment.rate-limit-max:3}")
    private long rateLimitMax;

    public List<CommentDtos.CommentVO> listByArticle(Long articleId) {
        List<Comment> comments = commentMapper.selectList(Wrappers.<Comment>lambdaQuery()
                .eq(Comment::getArticleId, articleId)
                .eq(Comment::getStatus, 1)
                .orderByAsc(Comment::getCreateTime));
        if (comments.isEmpty()) {
            return new ArrayList<>();
        }
        Set<Long> userIds = comments.stream().map(Comment::getUserId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, User> users = userIds.isEmpty() ? Collections.emptyMap()
                : userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(User::getUserId, u -> u));

        Map<Long, CommentDtos.CommentVO> voMap = new LinkedHashMap<>();
        for (Comment comment : comments) {
            CommentDtos.CommentVO vo = new CommentDtos.CommentVO();
            vo.setCommentId(comment.getCommentId());
            vo.setUserId(comment.getUserId());
            vo.setContent(comment.getContent());
            vo.setCreateTime(comment.getCreateTime());
            User user = users.get(comment.getUserId());
            if (user != null) {
                vo.setNickname(user.getNickname() == null ? user.getUsername() : user.getNickname());
                vo.setAvatar(user.getAvatar());
            }
            voMap.put(comment.getCommentId(), vo);
        }

        List<CommentDtos.CommentVO> roots = new ArrayList<>();
        for (Comment comment : comments) {
            CommentDtos.CommentVO vo = voMap.get(comment.getCommentId());
            Long parentId = comment.getParentId();
            CommentDtos.CommentVO parent = parentId == null || parentId == 0 ? null : voMap.get(parentId);
            if (parent == null) {
                roots.add(vo);
            } else {
                parent.getChildren().add(vo);
            }
        }
        return roots;
    }

    @Transactional(rollbackFor = Exception.class)
    public CommentDtos.CommentVO add(CommentDtos.CommentRequest request, Long userId, String ip) {
        Article article = articleMapper.selectById(request.getArticleId());
        if (article == null || !Objects.equals(article.getStatus(), 2)) {
            throw new BusinessException(404, "文章不存在或未发布");
        }
        String content = request.getContent() == null ? "" : request.getContent().trim();
        if (content.length() < 1 || content.length() > 500) {
            throw new BusinessException(400, "评论内容长度应为 1-500 个字符");
        }
        String hit = sensitiveWordFilter.firstHit(content);
        if (hit != null) {
            throw new BusinessException(400, "评论包含敏感词：" + hit);
        }

        String rateKey = "comment:rate:" + userId;
        long count = cacheService.increment(rateKey, rateLimitSeconds);
        if (count > rateLimitMax) {
            throw new BusinessException(429, "评论过于频繁，请稍后再试");
        }

        Comment comment = new Comment();
        comment.setArticleId(request.getArticleId());
        comment.setUserId(userId);
        comment.setParentId(request.getParentId() == null ? 0L : request.getParentId());
        comment.setContent(HtmlUtils.htmlEscape(content));
        comment.setStatus(0);
        comment.setIp(ip);
        commentMapper.insert(comment);

        User user = userMapper.selectById(userId);
        CommentDtos.CommentVO vo = new CommentDtos.CommentVO();
        vo.setCommentId(comment.getCommentId());
        vo.setUserId(userId);
        vo.setNickname(user == null ? null : (user.getNickname() == null ? user.getUsername() : user.getNickname()));
        vo.setContent(comment.getContent());
        vo.setCreateTime(comment.getCreateTime());
        return vo;
    }

    public PageResult<CommentDtos.CommentAdminVO> pageAdmin(long page, long size, Integer status, String keyword) {
        var wrapper = Wrappers.<Comment>lambdaQuery();
        if (status != null) {
            wrapper.eq(Comment::getStatus, status);
        }
        if (keyword != null && !keyword.isBlank()) {
            wrapper.like(Comment::getContent, keyword.trim());
        }
        wrapper.orderByDesc(Comment::getCreateTime);
        Page<Comment> result = commentMapper.selectPage(new Page<>(page, size), wrapper);

        List<Comment> records = result.getRecords();
        Set<Long> articleIds = records.stream().map(Comment::getArticleId).collect(Collectors.toSet());
        Set<Long> userIds = records.stream().map(Comment::getUserId).collect(Collectors.toSet());
        Map<Long, String> articleTitles = articleIds.isEmpty() ? Collections.emptyMap()
                : articleMapper.selectBatchIds(articleIds).stream()
                .collect(Collectors.toMap(Article::getArticleId, Article::getTitle));
        Map<Long, String> nicknames = userIds.isEmpty() ? Collections.emptyMap()
                : userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(User::getUserId,
                        u -> u.getNickname() == null ? u.getUsername() : u.getNickname()));

        List<CommentDtos.CommentAdminVO> list = new ArrayList<>();
        for (Comment comment : records) {
            CommentDtos.CommentAdminVO vo = new CommentDtos.CommentAdminVO();
            vo.setCommentId(comment.getCommentId());
            vo.setArticleId(comment.getArticleId());
            vo.setArticleTitle(articleTitles.get(comment.getArticleId()));
            vo.setUserId(comment.getUserId());
            vo.setNickname(nicknames.get(comment.getUserId()));
            vo.setContent(comment.getContent());
            vo.setStatus(comment.getStatus());
            vo.setIp(comment.getIp());
            vo.setCreateTime(comment.getCreateTime());
            list.add(vo);
        }
        return new PageResult<>(list, result.getTotal(), page, size);
    }

    @Transactional(rollbackFor = Exception.class)
    public void audit(Long id, Integer status) {
        if (status == null || status < 0 || status > 2) {
            throw new BusinessException(400, "非法的审核状态");
        }
        Comment comment = commentMapper.selectById(id);
        if (comment == null) {
            throw new BusinessException(404, "评论不存在");
        }
        Comment update = new Comment();
        update.setCommentId(id);
        update.setStatus(status);
        commentMapper.updateById(update);

        boolean wasApproved = Objects.equals(comment.getStatus(), 1);
        boolean nowApproved = status == 1;
        if (!wasApproved && nowApproved) {
            changeArticleCommentCount(comment.getArticleId(), 1);
        } else if (wasApproved && !nowApproved) {
            changeArticleCommentCount(comment.getArticleId(), -1);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        Comment comment = commentMapper.selectById(id);
        if (comment == null) {
            throw new BusinessException(404, "评论不存在");
        }
        commentMapper.deleteById(id);
        commentMapper.delete(Wrappers.<Comment>lambdaQuery().eq(Comment::getParentId, id));
        if (Objects.equals(comment.getStatus(), 1)) {
            changeArticleCommentCount(comment.getArticleId(), -1);
        }
    }

    private void changeArticleCommentCount(Long articleId, int delta) {
        if (articleId == null) {
            return;
        }
        String sql = delta > 0
                ? "comment_count = comment_count + 1"
                : "comment_count = GREATEST(comment_count - 1, 0)";
        articleMapper.update(null, Wrappers.<Article>lambdaUpdate()
                .eq(Article::getArticleId, articleId)
                .setSql(sql));
        cacheService.delete("blog:article:detail:" + articleId);
    }
}
