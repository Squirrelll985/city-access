package com.miaoqu.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.miaoqu.entity.Banner;
import org.apache.ibatis.annotations.Mapper;

/**
 * 轮播图数据访问接口
 */
@Mapper
public interface BannerMapper extends BaseMapper<Banner> {
}
