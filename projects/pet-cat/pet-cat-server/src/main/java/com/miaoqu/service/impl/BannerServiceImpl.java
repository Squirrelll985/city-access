package com.miaoqu.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.miaoqu.entity.Banner;
import com.miaoqu.mapper.BannerMapper;
import com.miaoqu.service.BannerService;
import org.springframework.stereotype.Service;

/**
 * 轮播图业务实现类
 */
@Service
public class BannerServiceImpl extends ServiceImpl<BannerMapper, Banner> implements BannerService {
}
