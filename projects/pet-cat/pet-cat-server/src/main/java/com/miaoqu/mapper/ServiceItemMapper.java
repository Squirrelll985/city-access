package com.miaoqu.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.miaoqu.entity.ServiceItem;
import org.apache.ibatis.annotations.Mapper;

/**
 * 服务项目数据访问接口
 */
@Mapper
public interface ServiceItemMapper extends BaseMapper<ServiceItem> {
}
