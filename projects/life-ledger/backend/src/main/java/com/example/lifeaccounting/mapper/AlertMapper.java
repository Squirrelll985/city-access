package com.example.lifeaccounting.mapper;

import com.example.lifeaccounting.entity.Alert;
import org.apache.ibatis.annotations.Mapper;
import java.util.List;

@Mapper
public interface AlertMapper {
    List<Alert> findByUserId(Long userId);
}
