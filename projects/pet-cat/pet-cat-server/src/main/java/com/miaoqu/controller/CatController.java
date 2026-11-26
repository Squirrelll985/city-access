package com.miaoqu.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.miaoqu.common.BizException;
import com.miaoqu.common.PageResult;
import com.miaoqu.common.Result;
import com.miaoqu.entity.CatBreed;
import com.miaoqu.entity.CatInfo;
import com.miaoqu.service.CatBreedService;
import com.miaoqu.service.CatInfoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 猫咪领养浏览接口
 */
@RestController
@RequestMapping("/api/cat")
public class CatController {

    @Autowired
    private CatInfoService catInfoService;

    @Autowired
    private CatBreedService catBreedService;

    /**
     * 品种列表
     */
    @GetMapping("/breed/list")
    public Result<List<CatBreed>> breeds() {
        return Result.success(catBreedService.list(Wrappers.<CatBreed>lambdaQuery()
                .orderByAsc(CatBreed::getSort)));
    }

    /**
     * 待领养猫咪分页列表
     */
    @GetMapping("/list")
    public Result<PageResult<CatInfo>> list(@RequestParam(defaultValue = "1") long page,
                                            @RequestParam(defaultValue = "8") long size,
                                            @RequestParam(required = false) Long breedId,
                                            @RequestParam(required = false) Integer gender,
                                            @RequestParam(required = false) String ageRange,
                                            @RequestParam(required = false) String keyword,
                                            @RequestParam(required = false) String city) {
        LambdaQueryWrapper<CatInfo> qw = Wrappers.<CatInfo>lambdaQuery()
                .eq(CatInfo::getStatus, 0)
                .orderByDesc(CatInfo::getCreateTime);
        if (breedId != null) {
            qw.eq(CatInfo::getBreedId, breedId);
        }
        if (gender != null) {
            qw.eq(CatInfo::getGender, gender);
        }
        if (StringUtils.hasText(city)) {
            qw.eq(CatInfo::getCity, city);
        }
        if (StringUtils.hasText(keyword)) {
            qw.and(w -> w.like(CatInfo::getName, keyword).or().like(CatInfo::getCatCharacter, keyword));
        }
        if (StringUtils.hasText(ageRange)) {
            String[] arr = ageRange.split("-");
            if (arr.length == 2) {
                qw.ge(CatInfo::getAgeMonth, Integer.parseInt(arr[0]))
                        .le(CatInfo::getAgeMonth, Integer.parseInt(arr[1]));
            }
        }
        Page<CatInfo> p = catInfoService.page(new Page<>(page, size), qw);
        List<CatInfo> records = p.getRecords();
        if (!records.isEmpty()) {
            List<Long> ids = records.stream().map(CatInfo::getBreedId)
                    .filter(Objects::nonNull).distinct().collect(Collectors.toList());
            if (!ids.isEmpty()) {
                Map<Long, String> map = catBreedService.listByIds(ids).stream()
                        .collect(Collectors.toMap(CatBreed::getId, CatBreed::getName, (a, b) -> a));
                records.forEach(c -> c.setBreedName(map.get(c.getBreedId())));
            }
        }
        return Result.success(PageResult.of(p.getTotal(), records, page, size));
    }

    /**
     * 猫咪详情
     */
    @GetMapping("/detail/{id}")
    public Result<CatInfo> detail(@PathVariable Long id) {
        CatInfo cat = catInfoService.getById(id);
        if (cat == null) {
            throw new BizException("猫咪信息不存在");
        }
        catInfoService.update(Wrappers.<CatInfo>lambdaUpdate()
                .eq(CatInfo::getId, id)
                .setSql("view_count = view_count + 1"));
        cat.setViewCount((cat.getViewCount() == null ? 0 : cat.getViewCount()) + 1);
        if (cat.getBreedId() != null) {
            CatBreed breed = catBreedService.getById(cat.getBreedId());
            if (breed != null) {
                cat.setBreedName(breed.getName());
            }
        }
        return Result.success(cat);
    }
}
