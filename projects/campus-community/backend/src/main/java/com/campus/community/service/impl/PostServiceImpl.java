package com.campus.community.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.community.common.BusinessException;
import com.campus.community.common.PageResult;
import com.campus.community.dto.PostDTO;
import com.campus.community.entity.*;
import com.campus.community.mapper.*;
import com.campus.community.security.SecurityUtils;
import com.campus.community.service.PostService;
import com.campus.community.vo.PostVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PostServiceImpl implements PostService {

    private final ForumPostMapper postMapper;
    private final ForumCategoryMapper categoryMapper;
    private final SysUserMapper userMapper;
    private final PostLikeMapper likeMapper;
    private final PostFavoriteMapper favoriteMapper;

    @Override
    public PageResult<PostVO> list(Long categoryId, String keyword, String tag, int page, int size) {
        LambdaQueryWrapper<ForumPost> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ForumPost::getIsHidden, 0).eq(ForumPost::getStatus, 1);
        if (categoryId != null) wrapper.eq(ForumPost::getCategoryId, categoryId);
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(ForumPost::getTitle, keyword).or().like(ForumPost::getContent, keyword));
        }
        if (StringUtils.hasText(tag)) wrapper.like(ForumPost::getTags, tag);
        wrapper.orderByDesc(ForumPost::getIsTop).orderByDesc(ForumPost::getCreateTime);
        Page<ForumPost> p = postMapper.selectPage(new Page<>(page, size), wrapper);
        return PageResult.of(p.getRecords().stream().map(this::toVO).collect(Collectors.toList()),
                p.getTotal(), p.getCurrent(), p.getSize());
    }

    @Override
    public PostVO getById(Long id) {
        ForumPost post = postMapper.selectById(id);
        if (post == null) throw new BusinessException("帖子不存在");
        post.setViewCount(post.getViewCount() + 1);
        postMapper.updateById(post);
        return toVO(post);
    }

    @Override
    public void create(PostDTO dto) {
        ForumPost post = new ForumPost();
        BeanUtils.copyProperties(dto, post);
        post.setUserId(getCurrentUserId());
        post.setViewCount(0);
        post.setLikeCount(0);
        post.setCommentCount(0);
        post.setFavoriteCount(0);
        post.setIsTop(0);
        post.setIsHidden(0);
        post.setStatus(1);
        postMapper.insert(post);
    }

    @Override
    public void update(Long id, PostDTO dto) {
        ForumPost post = postMapper.selectById(id);
        if (post == null) throw new BusinessException("帖子不存在");
        if (StringUtils.hasText(dto.getTitle())) post.setTitle(dto.getTitle());
        if (StringUtils.hasText(dto.getContent())) post.setContent(dto.getContent());
        if (dto.getCategoryId() != null) post.setCategoryId(dto.getCategoryId());
        if (dto.getCoverImage() != null) post.setCoverImage(dto.getCoverImage());
        if (dto.getTags() != null) post.setTags(dto.getTags());
        postMapper.updateById(post);
    }

    @Override
    public void delete(Long id) {
        postMapper.deleteById(id);
    }

    @Override
    public void like(Long id) {
        Long userId = getCurrentUserId();
        Long count = likeMapper.selectCount(new LambdaQueryWrapper<PostLike>()
                .eq(PostLike::getPostId, id).eq(PostLike::getUserId, userId));
        ForumPost post = postMapper.selectById(id);
        if (count > 0) {
            likeMapper.delete(new LambdaQueryWrapper<PostLike>()
                    .eq(PostLike::getPostId, id).eq(PostLike::getUserId, userId));
            post.setLikeCount(Math.max(0, post.getLikeCount() - 1));
        } else {
            PostLike like = new PostLike();
            like.setPostId(id);
            like.setUserId(userId);
            likeMapper.insert(like);
            post.setLikeCount(post.getLikeCount() + 1);
        }
        postMapper.updateById(post);
    }

    @Override
    public void favorite(Long id) {
        Long userId = getCurrentUserId();
        Long count = favoriteMapper.selectCount(new LambdaQueryWrapper<PostFavorite>()
                .eq(PostFavorite::getPostId, id).eq(PostFavorite::getUserId, userId));
        ForumPost post = postMapper.selectById(id);
        if (count > 0) {
            favoriteMapper.delete(new LambdaQueryWrapper<PostFavorite>()
                    .eq(PostFavorite::getPostId, id).eq(PostFavorite::getUserId, userId));
            post.setFavoriteCount(Math.max(0, post.getFavoriteCount() - 1));
        } else {
            PostFavorite fav = new PostFavorite();
            fav.setPostId(id);
            fav.setUserId(userId);
            favoriteMapper.insert(fav);
            post.setFavoriteCount(post.getFavoriteCount() + 1);
        }
        postMapper.updateById(post);
    }

    @Override
    public void top(Long id, Integer isTop) {
        ForumPost post = postMapper.selectById(id);
        post.setIsTop(isTop);
        postMapper.updateById(post);
    }

    @Override
    public void hide(Long id, Integer isHidden) {
        ForumPost post = postMapper.selectById(id);
        post.setIsHidden(isHidden);
        postMapper.updateById(post);
    }

    @Override
    public List<PostVO> hotPosts(int limit) {
        List<ForumPost> posts = postMapper.selectList(new LambdaQueryWrapper<ForumPost>()
                .eq(ForumPost::getIsHidden, 0).eq(ForumPost::getStatus, 1)
                .orderByDesc(ForumPost::getLikeCount).last("LIMIT " + limit));
        return posts.stream().map(this::toVO).collect(Collectors.toList());
    }

    @Override
    public PageResult<PostVO> myPosts(int page, int size) {
        Page<ForumPost> p = postMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<ForumPost>().eq(ForumPost::getUserId, getCurrentUserId())
                        .orderByDesc(ForumPost::getCreateTime));
        return PageResult.of(p.getRecords().stream().map(this::toVO).collect(Collectors.toList()),
                p.getTotal(), p.getCurrent(), p.getSize());
    }

    @Override
    public PageResult<PostVO> myFavorites(int page, int size) {
        Long userId = getCurrentUserId();
        List<Long> postIds = favoriteMapper.selectList(new LambdaQueryWrapper<PostFavorite>()
                .eq(PostFavorite::getUserId, userId)).stream().map(PostFavorite::getPostId).collect(Collectors.toList());
        if (postIds.isEmpty()) return PageResult.of(List.of(), 0, page, size);
        Page<ForumPost> p = postMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<ForumPost>().in(ForumPost::getId, postIds).orderByDesc(ForumPost::getCreateTime));
        return PageResult.of(p.getRecords().stream().map(this::toVO).collect(Collectors.toList()),
                p.getTotal(), p.getCurrent(), p.getSize());
    }

    @Override
    public List<ForumCategory> categories() {
        return categoryMapper.selectList(new LambdaQueryWrapper<ForumCategory>()
                .eq(ForumCategory::getStatus, 1).orderByAsc(ForumCategory::getSort));
    }

    private PostVO toVO(ForumPost post) {
        PostVO vo = new PostVO();
        BeanUtils.copyProperties(post, vo);
        if (post.getContent() != null && post.getContent().length() > 150) {
            vo.setSummary(post.getContent().substring(0, 150) + "...");
        } else {
            vo.setSummary(post.getContent());
        }
        SysUser author = userMapper.selectById(post.getUserId());
        if (author != null) {
            vo.setAuthorName(author.getNickname());
            vo.setAuthorAvatar(author.getAvatar());
        }
        ForumCategory cat = categoryMapper.selectById(post.getCategoryId());
        if (cat != null) vo.setCategoryName(cat.getCategoryName());
        Long userId = getCurrentUserIdOrNull();
        if (userId != null) {
            vo.setLiked(likeMapper.selectCount(new LambdaQueryWrapper<PostLike>()
                    .eq(PostLike::getPostId, post.getId()).eq(PostLike::getUserId, userId)) > 0);
            vo.setFavorited(favoriteMapper.selectCount(new LambdaQueryWrapper<PostFavorite>()
                    .eq(PostFavorite::getPostId, post.getId()).eq(PostFavorite::getUserId, userId)) > 0);
        }
        return vo;
    }

    private Long getCurrentUserId() {
        Long id = getCurrentUserIdOrNull();
        if (id == null) throw new BusinessException(401, "未登录");
        return id;
    }

    private Long getCurrentUserIdOrNull() {
        String username = SecurityUtils.getCurrentUsername();
        if (username == null) return null;
        SysUser user = userMapper.selectOne(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username));
        return user != null ? user.getId() : null;
    }
}
