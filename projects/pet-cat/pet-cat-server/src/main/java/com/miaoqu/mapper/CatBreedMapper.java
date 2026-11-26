package com.miaoqu.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.miaoqu.entity.CatBreed;
import org.apache.ibatis.annotations.Mapper;

/**
 * 猫咪品种数据访问接口
 */
@Mapper
public interface CatBreedMapper extends BaseMapper<CatBreed> {
}
