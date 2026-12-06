package com.campus.community.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.community.common.BusinessException;
import com.campus.community.dto.CommentDTO;
import com.campus.community.entity.ForumComment;
import com.campus.community.entity.ForumPost;
import com.campus.community.entity.SysUser;
import com.campus.community.mapper.ForumCommentMapper;
import com.campus.community.mapper.ForumPostMapper;
import com.campus.community.mapper.SysUserMapper;
import com.campus.community.security.SecurityUtils;
import com.campus.community.service.CommentService;
import com.campus.community.vo.CommentVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CommentServiceImpl implements CommentService {

    private final ForumCommentMapper commentMapper;
    private final ForumPostMapper postMapper;
    private final SysUserMapper userMapper;

    @Override
    public List<CommentVO> listByPostId(Long postId) {
        List<ForumComment> comments = commentMapper.selectList(new LambdaQueryWrapper<ForumComment>()
                .eq(ForumComment::getPostId, postId).orderByAsc(ForumComment::getCreateTime));
        Map<Long, List<ForumComment>> grouped = comments.stream()
                .collect(Collectors.groupingBy(c -> c.getParentId() == null ? 0L : c.getParentId()));
        return buildTree(grouped, 0L);
    }

    @Override
    public void create(Long postId, CommentDTO dto) {
        ForumPost post = postMapper.selectById(postId);
        if (post == null) throw new BusinessException("帖子不存在");
        ForumComment comment = new ForumComment();
        comment.setPostId(postId);
        comment.setUserId(getCurrentUserId());
        comment.setContent(dto.getContent());
        comment.setParentId(dto.getParentId() != null ? dto.getParentId() : 0L);
        comment.setLikeCount(0);
        commentMapper.insert(comment);
        post.setCommentCount(post.getCommentCount() + 1);
        postMapper.updateById(post);
    }

    @Override
    public void delete(Long id) {
        ForumComment comment = commentMapper.selectById(id);
        if (comment != null) {
            commentMapper.deleteById(id);
            ForumPost post = postMapper.selectById(comment.getPostId());
            if (post != null) {
                post.setCommentCount(Math.max(0, post.getCommentCount() - 1));
                postMapper.updateById(post);
            }
        }
    }

    @Override
    public List<CommentVO> myComments() {
        List<ForumComment> comments = commentMapper.selectList(new LambdaQueryWrapper<ForumComment>()
                .eq(ForumComment::getUserId, getCurrentUserId()).orderByDesc(ForumComment::getCreateTime));
        return comments.stream().map(c -> {
            CommentVO vo = toVO(c);
            return vo;
        }).collect(Collectors.toList());
    }

    private List<CommentVO> buildTree(Map<Long, List<ForumComment>> grouped, Long parentId) {
        return grouped.getOrDefault(parentId, new ArrayList<>()).stream().map(c -> {
            CommentVO vo = toVO(c);
            vo.setReplies(buildTree(grouped, c.getId()));
            return vo;
        }).collect(Collectors.toList());
    }

    private CommentVO toVO(ForumComment comment) {
        CommentVO vo = new CommentVO();
        BeanUtils.copyProperties(comment, vo);
        SysUser user = userMapper.selectById(comment.getUserId());
        if (user != null) {
            vo.setAuthorName(user.getNickname());
            vo.setAuthorAvatar(user.getAvatar());
        }
        return vo;
    }

    private Long getCurrentUserId() {
        SysUser user = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, SecurityUtils.getCurrentUsername()));
        return user.getId();
    }
}
