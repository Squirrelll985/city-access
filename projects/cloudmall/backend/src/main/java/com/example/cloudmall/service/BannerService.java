package com.example.cloudmall.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.example.cloudmall.common.BizException;
import com.example.cloudmall.entity.Banner;
import com.example.cloudmall.mapper.BannerMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class BannerService {

    private final BannerMapper bannerMapper;

    public List<Banner> listActive() {
        return bannerMapper.selectList(Wrappers.<Banner>lambdaQuery()
                .eq(Banner::getStatus, 1)
                .orderByAsc(Banner::getSort));
    }

    public List<Banner> listAll() {
        return bannerMapper.selectList(Wrappers.<Banner>lambdaQuery().orderByAsc(Banner::getSort));
    }

    public void save(Banner banner) {
        if (banner.getImage() == null || banner.getImage().isBlank()) {
            throw new BizException("请上传轮播图");
        }
        if (banner.getStatus() == null) {
            banner.setStatus(1);
        }
        if (banner.getSort() == null) {
            banner.setSort(0);
        }
        bannerMapper.insert(banner);
    }

    public void update(Banner banner) {
        if (banner.getId() == null || bannerMapper.selectById(banner.getId()) == null) {
            throw new BizException("轮播图不存在");
        }
        bannerMapper.updateById(banner);
    }

    public void delete(Long id) {
        bannerMapper.deleteById(id);
    }
}
