package com.miaoqu.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.miaoqu.entity.CatInfo;
import com.miaoqu.mapper.CatInfoMapper;
import com.miaoqu.service.CatInfoService;
import org.springframework.stereotype.Service;

/**
 * 待领养猫咪业务实现类
 */
@Service
public class CatInfoServiceImpl extends ServiceImpl<CatInfoMapper, CatInfo> implements CatInfoService {
}
