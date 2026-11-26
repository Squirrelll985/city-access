package com.miaoqu.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.miaoqu.entity.SysUser;
import com.miaoqu.mapper.SysUserMapper;
import com.miaoqu.service.SysUserService;
import org.springframework.stereotype.Service;

/**
 * 前台用户业务实现类
 */
@Service
public class SysUserServiceImpl extends ServiceImpl<SysUserMapper, SysUser> implements SysUserService {
}
