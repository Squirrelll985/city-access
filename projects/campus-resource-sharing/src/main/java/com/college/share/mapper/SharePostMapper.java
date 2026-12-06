package com.college.share.mapper;

import com.college.share.dto.PostListItem;
import com.college.share.entity.SharePost;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface SharePostMapper {
    int insert(SharePost p);

    int update(SharePost p);

    int delete(@Param("id") Long id);

    SharePost findById(@Param("id") Long id);

    List<PostListItem> pageWithAuthor(
            @Param("keyword") String keyword,
            @Param("offset") int offset,
            @Param("limit") int limit);

    long count(@Param("keyword") String keyword);

    List<PostListItem> pageByUserWithAuthor(
            @Param("userId") long userId,
            @Param("offset") int offset,
            @Param("limit") int limit);

    long countByUser(@Param("userId") long userId);

    int incrementView(@Param("id") Long id);

    int incrementLike(@Param("id") Long id, @Param("delta") int delta);
}
