package com.example.lifeaccounting.mapper;

import com.example.lifeaccounting.entity.Category;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface CategoryMapper {
    List<Category> findByUserId(Long userId);
    int insert(Category category);
    int update(Category category);
    int deleteById(@Param("id") Long id, @Param("userId") Long userId);
    int insertRule(@Param("userId") Long userId, @Param("categoryId") Long categoryId, @Param("keyword") String keyword, @Param("merchant") String merchant, @Param("minAmount") java.math.BigDecimal minAmount, @Param("maxAmount") java.math.BigDecimal maxAmount);
}
