package com.miaoqu.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.miaoqu.entity.CatBreed;
import com.miaoqu.mapper.CatBreedMapper;
import com.miaoqu.service.CatBreedService;
import org.springframework.stereotype.Service;

/**
 * 猫咪品种业务实现类
 */
@Service
public class CatBreedServiceImpl extends ServiceImpl<CatBreedMapper, CatBreed> implements CatBreedService {
}
