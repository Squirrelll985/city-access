package com.campus.community.service;

import com.campus.community.common.PageResult;
import com.campus.community.dto.PostDTO;
import com.campus.community.entity.ForumCategory;
import com.campus.community.vo.PostVO;

import java.util.List;

public interface PostService {
    PageResult<PostVO> list(Long categoryId, String keyword, String tag, int page, int size);
    PostVO getById(Long id);
    void create(PostDTO dto);
    void update(Long id, PostDTO dto);
    void delete(Long id);
    void like(Long id);
    void favorite(Long id);
    void top(Long id, Integer isTop);
    void hide(Long id, Integer isHidden);
    List<PostVO> hotPosts(int limit);
    PageResult<PostVO> myPosts(int page, int size);
    PageResult<PostVO> myFavorites(int page, int size);
    List<ForumCategory> categories();
}
