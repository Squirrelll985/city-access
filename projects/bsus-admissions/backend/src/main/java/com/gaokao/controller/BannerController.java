package com.gaokao.controller;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.gaokao.common.R;
import com.gaokao.entity.BannerConfig;
import com.gaokao.mapper.BannerConfigMapper;
import com.gaokao.security.PublicApi;
import com.gaokao.security.RequireRole;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 首页轮播图：游客可见，管理员可增删改 */
@RestController
@RequestMapping("/api/banner")
@RequiredArgsConstructor
public class BannerController {

    private final BannerConfigMapper bannerMapper;

    @PublicApi
    @GetMapping("/list")
    public R<List<BannerConfig>> list() {
        return R.ok(bannerMapper.selectList(Wrappers.<BannerConfig>lambdaQuery()
                .eq(BannerConfig::getEnabled, 1)
                .orderByAsc(BannerConfig::getSort)));
    }

    @GetMapping("/all")
    @RequireRole("ADMIN")
    public R<List<BannerConfig>> all() {
        return R.ok(bannerMapper.selectList(Wrappers.<BannerConfig>lambdaQuery()
                .orderByAsc(BannerConfig::getSort)));
    }

    @PostMapping
    @RequireRole("ADMIN")
    public R<BannerConfig> create(@RequestBody BannerConfig banner) {
        banner.setId(null);
        if (banner.getEnabled() == null) {
            banner.setEnabled(1);
        }
        if (banner.getSort() == null) {
            banner.setSort(0);
        }
        bannerMapper.insert(banner);
        return R.ok("新增成功", banner);
    }

    @PutMapping("/{id}")
    @RequireRole("ADMIN")
    public R<BannerConfig> update(@PathVariable Long id, @RequestBody BannerConfig banner) {
        banner.setId(id);
        bannerMapper.updateById(banner);
        return R.ok("保存成功", bannerMapper.selectById(id));
    }

    @DeleteMapping("/{id}")
    @RequireRole("ADMIN")
    public R<Void> delete(@PathVariable Long id) {
        bannerMapper.deleteById(id);
        return R.ok("已删除", null);
    }
}
