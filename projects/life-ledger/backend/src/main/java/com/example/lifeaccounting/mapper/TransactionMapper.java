package com.example.lifeaccounting.mapper;

import com.example.lifeaccounting.entity.Transaction;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface TransactionMapper {
    List<Transaction> findByUserId(@Param("userId") Long userId, @Param("type") String type, @Param("keyword") String keyword);
    int insert(Transaction transaction);
    int update(Transaction transaction);
    int deleteById(@Param("id") Long id, @Param("userId") Long userId);
}
