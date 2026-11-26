package com.miaoqu.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.miaoqu.entity.CatAdoption;
import com.miaoqu.mapper.CatAdoptionMapper;
import com.miaoqu.service.CatAdoptionService;
import org.springframework.stereotype.Service;

/**
 * 领养申请业务实现类
 */
@Service
public class CatAdoptionServiceImpl extends ServiceImpl<CatAdoptionMapper, CatAdoption> implements CatAdoptionService {
}
