package com.college.share.mapper;

import com.college.share.entity.MarketingActivity;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface MarketingActivityMapper {
    int insert(MarketingActivity a);

    int update(MarketingActivity a);

    int delete(@Param("id") Long id);

    MarketingActivity findById(@Param("id") Long id);

    List<MarketingActivity> search(
            @Param("keyword") String keyword,
            @Param("activityType") String activityType,
            @Param("sort") String sort,
            @Param("offset") int offset,
            @Param("limit") int limit);

    long countSearch(@Param("keyword") String keyword, @Param("activityType") String activityType);

    int incrementHeat(@Param("id") Long id, @Param("delta") int delta);

    List<MarketingActivity> listByCreator(
            @Param("creatorId") long creatorId,
            @Param("offset") int offset,
            @Param("limit") int limit);

    long countByCreator(@Param("creatorId") long creatorId);
}
