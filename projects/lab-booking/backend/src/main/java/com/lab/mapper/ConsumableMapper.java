package com.lab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lab.entity.Consumable;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

/**
 * 耗材 Mapper
 */
@Mapper
public interface ConsumableMapper extends BaseMapper<Consumable> {

    /** 库存低于预警值的耗材数量 */
    @Select("SELECT COUNT(*) FROM consumable WHERE stock <= warn_stock")
    long countLowStock();
}
