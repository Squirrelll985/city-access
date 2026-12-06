package com.college.share.service;

import com.college.share.common.BizException;
import com.college.share.dto.*;
import com.college.share.entity.Comment;
import com.college.share.entity.SharePost;
import com.college.share.entity.SysUser;
import com.college.share.mapper.CommentMapper;
import com.college.share.mapper.MarketingActivityMapper;
import com.college.share.mapper.PostLikeMapper;
import com.college.share.mapper.SharePostMapper;
import com.college.share.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PostService {

    private final SharePostMapper postMapper;
    private final CommentMapper commentMapper;
    private final PostLikeMapper postLikeMapper;
    private final MarketingActivityMapper activityMapper;
    private final SysUserMapper userMapper;

    public PageResult<PostListItem> page(String keyword, int page, int pageSize) {
        int p = Math.max(page, 1);
        int ps = Math.min(Math.max(pageSize, 1), 50);
        int offset = (p - 1) * ps;
        String kw = keyword == null || keyword.isBlank() ? null : keyword.trim();
        long total = postMapper.count(kw);
        var records = postMapper.pageWithAuthor(kw, offset, ps);
        return new PageResult<>(records, total, p, ps);
    }

    public PageResult<PostListItem> myPosts(long userId, int page, int pageSize) {
        int p = Math.max(page, 1);
        int ps = Math.min(Math.max(pageSize, 1), 50);
        int offset = (p - 1) * ps;
        long total = postMapper.countByUser(userId);
        var records = postMapper.pageByUserWithAuthor(userId, offset, ps);
        return new PageResult<>(records, total, p, ps);
    }

    @Transactional
    public PostDetailView getDetail(long id, Long currentUserId) {
        SharePost post = postMapper.findById(id);
        if (post == null) {
            throw new BizException("帖子不存在");
        }
        postMapper.incrementView(id);
        SysUser author = userMapper.findById(post.getUserId());
        PostDetailView v = new PostDetailView();
        v.setId(post.getId());
        v.setUserId(post.getUserId());
        v.setAuthorNickname(author != null ? author.getNickname() : "");
        v.setActivityId(post.getActivityId());
        v.setTitle(post.getTitle());
        v.setContent(post.getContent());
        v.setTags(post.getTags());
        v.setViewCount(post.getViewCount() == null ? 1 : post.getViewCount() + 1);
        v.setLikeCount(post.getLikeCount());
        v.setCreatedAt(post.getCreatedAt());
        if (currentUserId != null) {
            v.setLikedByMe(postLikeMapper.exists(id, currentUserId) > 0);
        } else {
            v.setLikedByMe(false);
        }
        return v;
    }

    @Transactional
    public long create(long userId, PostSaveRequest req) {
        if (req.getActivityId() != null && activityMapper.findById(req.getActivityId()) == null) {
            throw new BizException("关联活动不存在");
        }
        SharePost p = SharePost.builder()
                .userId(userId)
                .activityId(req.getActivityId())
                .title(req.getTitle().trim())
                .content(req.getContent())
                .tags(req.getTags())
                .viewCount(0)
                .likeCount(0)
                .build();
        postMapper.insert(p);
        if (req.getActivityId() != null) {
            activityMapper.incrementHeat(req.getActivityId(), 3);
        }
        return p.getId();
    }

    @Transactional
    public void update(long userId, long id, PostSaveRequest req) {
        SharePost old = postMapper.findById(id);
        if (old == null) {
            throw new BizException("帖子不存在");
        }
        if (!old.getUserId().equals(userId)) {
            throw new BizException("无权修改");
        }
        if (req.getActivityId() != null && activityMapper.findById(req.getActivityId()) == null) {
            throw new BizException("关联活动不存在");
        }
        SharePost p = SharePost.builder()
                .id(id)
                .title(req.getTitle().trim())
                .content(req.getContent())
                .tags(req.getTags())
                .activityId(req.getActivityId())
                .build();
        postMapper.update(p);
    }

    @Transactional
    public void delete(long userId, long id) {
        SharePost old = postMapper.findById(id);
        if (old == null) {
            throw new BizException("帖子不存在");
        }
        if (!old.getUserId().equals(userId)) {
            throw new BizException("无权删除");
        }
        postMapper.delete(id);
    }

    @Transactional
    public boolean toggleLike(long userId, long postId) {
        if (postMapper.findById(postId) == null) {
            throw new BizException("帖子不存在");
        }
        if (postLikeMapper.exists(postId, userId) > 0) {
            postLikeMapper.delete(postId, userId);
            postMapper.incrementLike(postId, -1);
            return false;
        }
        postLikeMapper.insert(postId, userId);
        postMapper.incrementLike(postId, 1);
        return true;
    }

    public List<CommentView> listComments(long postId) {
        if (postMapper.findById(postId) == null) {
            throw new BizException("帖子不存在");
        }
        return commentMapper.listViewsByPost(postId);
    }

    @Transactional
    public long addComment(long userId, long postId, CommentCreateRequest req) {
        if (postMapper.findById(postId) == null) {
            throw new BizException("帖子不存在");
        }
        Comment c = Comment.builder()
                .postId(postId)
                .userId(userId)
                .content(req.getContent().trim())
                .build();
        commentMapper.insert(c);
        return c.getId();
    }
}
