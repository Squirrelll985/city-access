package com.college.share.mapper;

import com.college.share.entity.MarketingActivity;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface FavoriteActivityMapper {
    int insert(@Param("userId") Long userId, @Param("activityId") Long activityId);

    int delete(@Param("userId") Long userId, @Param("activityId") Long activityId);

    int exists(@Param("userId") Long userId, @Param("activityId") Long activityId);

    List<MarketingActivity> listFavoriteActivities(
            @Param("userId") long userId,
            @Param("offset") int offset,
            @Param("limit") int limit);

    long countFavoriteActivities(@Param("userId") long userId);
}
