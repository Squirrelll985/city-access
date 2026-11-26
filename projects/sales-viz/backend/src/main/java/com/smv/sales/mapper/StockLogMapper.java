package com.smv.sales.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smv.sales.entity.StockLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * StockLog 数据访问层
 */
@Mapper
public interface StockLogMapper extends BaseMapper<StockLog> {
}
