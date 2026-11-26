package com.miaoqu.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.miaoqu.entity.CatInfo;
import org.apache.ibatis.annotations.Mapper;

/**
 * 待领养猫咪数据访问接口
 */
@Mapper
public interface CatInfoMapper extends BaseMapper<CatInfo> {
}
