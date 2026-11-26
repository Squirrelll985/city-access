package com.example.cloudmall.controller;

import com.example.cloudmall.common.Result;
import com.example.cloudmall.entity.Banner;
import com.example.cloudmall.service.BannerService;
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

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class BannerController {

    private final BannerService bannerService;

    @GetMapping("/banners")
    public Result<List<Banner>> listActive() {
        return Result.ok(bannerService.listActive());
    }

    @GetMapping("/admin/banners")
    public Result<List<Banner>> listAll() {
        return Result.ok(bannerService.listAll());
    }

    @PostMapping("/admin/banners")
    public Result<Void> save(@RequestBody Banner banner) {
        bannerService.save(banner);
        return Result.ok();
    }

    @PutMapping("/admin/banners/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody Banner banner) {
        banner.setId(id);
        bannerService.update(banner);
        return Result.ok();
    }

    @DeleteMapping("/admin/banners/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        bannerService.delete(id);
        return Result.ok();
    }
}
