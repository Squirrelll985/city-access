package com.miaoqu.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.miaoqu.entity.SysAdmin;
import com.miaoqu.mapper.SysAdminMapper;
import com.miaoqu.service.SysAdminService;
import org.springframework.stereotype.Service;

/**
 * 管理员业务实现类
 */
@Service
public class SysAdminServiceImpl extends ServiceImpl<SysAdminMapper, SysAdmin> implements SysAdminService {
}
