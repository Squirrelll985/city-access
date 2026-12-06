package com.example.lifeaccounting.mapper;

import com.example.lifeaccounting.entity.Budget;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface BudgetMapper {
    List<Budget> findByUserId(@Param("userId") Long userId, @Param("month") String month);
    Budget findExisting(@Param("userId") Long userId, @Param("budgetMonth") String budgetMonth, @Param("categoryId") Long categoryId);
    int insert(Budget budget);
    int incrementAmount(Budget budget);
}
