package com.college.share.mapper;

import org.apache.ibatis.annotations.Param;

public interface PostLikeMapper {
    int insert(@Param("postId") Long postId, @Param("userId") Long userId);

    int delete(@Param("postId") Long postId, @Param("userId") Long userId);

    int exists(@Param("postId") Long postId, @Param("userId") Long userId);
}
