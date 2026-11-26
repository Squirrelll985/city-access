package com.miaoqu.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.miaoqu.entity.ServiceItem;
import com.miaoqu.mapper.ServiceItemMapper;
import com.miaoqu.service.ServiceItemService;
import org.springframework.stereotype.Service;

/**
 * 服务项目业务实现类
 */
@Service
public class ServiceItemServiceImpl extends ServiceImpl<ServiceItemMapper, ServiceItem> implements ServiceItemService {
}
