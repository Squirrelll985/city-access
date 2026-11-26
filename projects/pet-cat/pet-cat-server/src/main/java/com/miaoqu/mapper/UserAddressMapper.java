package com.miaoqu.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.miaoqu.entity.UserAddress;
import org.apache.ibatis.annotations.Mapper;

/**
 * 收货地址数据访问接口
 */
@Mapper
public interface UserAddressMapper extends BaseMapper<UserAddress> {
}
