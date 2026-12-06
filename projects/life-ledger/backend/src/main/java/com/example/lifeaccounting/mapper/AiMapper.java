package com.example.lifeaccounting.mapper;

import com.example.lifeaccounting.entity.Recommendation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface AiMapper {
    int insertParseLog(@Param("userId") Long userId, @Param("inputType") String inputType, @Param("inputContent") String inputContent, @Param("parsedResult") String parsedResult);
    int insertRecommendation(Recommendation recommendation);
    List<Recommendation> findRecommendations(Long userId);
    int insertChatMessage(@Param("userId") Long userId, @Param("role") String role, @Param("content") String content);
}
