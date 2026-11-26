package com.miaoqu.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.miaoqu.entity.UserAddress;
import com.miaoqu.mapper.UserAddressMapper;
import com.miaoqu.service.UserAddressService;
import org.springframework.stereotype.Service;

/**
 * 收货地址业务实现类
 */
@Service
public class UserAddressServiceImpl extends ServiceImpl<UserAddressMapper, UserAddress> implements UserAddressService {
}
