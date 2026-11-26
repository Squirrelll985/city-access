package com.miaoqu.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.miaoqu.entity.CatAdoption;
import org.apache.ibatis.annotations.Mapper;

/**
 * 领养申请数据访问接口
 */
@Mapper
public interface CatAdoptionMapper extends BaseMapper<CatAdoption> {
}
