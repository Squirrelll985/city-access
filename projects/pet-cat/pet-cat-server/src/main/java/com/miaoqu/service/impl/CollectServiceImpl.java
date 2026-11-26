package com.miaoqu.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.miaoqu.entity.Collect;
import com.miaoqu.mapper.CollectMapper;
import com.miaoqu.service.CollectService;
import org.springframework.stereotype.Service;

/**
 * 收藏业务实现类
 */
@Service
public class CollectServiceImpl extends ServiceImpl<CollectMapper, Collect> implements CollectService {
}
