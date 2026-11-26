package com.miaoqu.controller.admin;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.miaoqu.common.BizException;
import com.miaoqu.common.PageResult;
import com.miaoqu.common.Result;
import com.miaoqu.entity.CatAdoption;
import com.miaoqu.entity.CatBreed;
import com.miaoqu.entity.CatInfo;
import com.miaoqu.entity.SysUser;
import com.miaoqu.service.CatAdoptionService;
import com.miaoqu.service.CatBreedService;
import com.miaoqu.service.CatInfoService;
import com.miaoqu.service.SysUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 后台猫咪档案、品种与领养审核接口
 */
@RestController
@RequestMapping("/api/admin")
public class AdminCatController {

    @Autowired
    private CatInfoService catInfoService;

    @Autowired
    private CatBreedService breedService;

    @Autowired
    private CatAdoptionService adoptionService;

    @Autowired
    private SysUserService userService;

    // ==================== 猫咪档案 ====================

    @GetMapping("/cat/list")
    public Result<PageResult<CatInfo>> catList(@RequestParam(defaultValue = "1") long page,
                                               @RequestParam(defaultValue = "8") long size,
                                               @RequestParam(required = false) String keyword,
                                               @RequestParam(required = false) Long breedId,
                                               @RequestParam(required = false) Integer status) {
        LambdaQueryWrapper<CatInfo> qw = Wrappers.<CatInfo>lambdaQuery()
                .orderByDesc(CatInfo::getCreateTime);
        if (StringUtils.hasText(keyword)) {
            qw.like(CatInfo::getName, keyword);
        }
        if (breedId != null) {
            qw.eq(CatInfo::getBreedId, breedId);
        }
        if (status != null) {
            qw.eq(CatInfo::getStatus, status);
        }
        Page<CatInfo> p = catInfoService.page(new Page<>(page, size), qw);
        List<CatInfo> records = p.getRecords();
        if (!records.isEmpty()) {
            List<Long> ids = records.stream().map(CatInfo::getBreedId)
                    .filter(java.util.Objects::nonNull).distinct().collect(Collectors.toList());
            if (!ids.isEmpty()) {
                Map<Long, String> map = breedService.listByIds(ids).stream()
                        .collect(Collectors.toMap(CatBreed::getId, CatBreed::getName, (a, b) -> a));
                records.forEach(c -> c.setBreedName(map.get(c.getBreedId())));
            }
        }
        return Result.success(PageResult.of(p.getTotal(), records, page, size));
    }

    @PostMapping("/cat/save")
    public Result<Void> saveCat(@RequestBody CatInfo cat) {
        if (!StringUtils.hasText(cat.getName())) {
            throw new BizException("请填写猫咪名字");
        }
        if (cat.getId() == null) {
            cat.setViewCount(0);
            cat.setCreateTime(LocalDateTime.now());
            if (cat.getStatus() == null) {
                cat.setStatus(0);
            }
            catInfoService.save(cat);
        } else {
            catInfoService.updateById(cat);
        }
        return Result.success("保存成功", null);
    }

    @DeleteMapping("/cat/{id}")
    public Result<Void> deleteCat(@PathVariable Long id) {
        catInfoService.removeById(id);
        return Result.success("已删除", null);
    }

    @PutMapping("/cat/{id}/status")
    public Result<Void> catStatus(@PathVariable Long id, @RequestParam Integer status) {
        CatInfo cat = new CatInfo();
        cat.setId(id);
        cat.setStatus(status);
        catInfoService.updateById(cat);
        return Result.success();
    }

    // ==================== 品种 ====================

    @GetMapping("/breed/list")
    public Result<List<CatBreed>> breedList() {
        return Result.success(breedService.list(Wrappers.<CatBreed>lambdaQuery()
                .orderByAsc(CatBreed::getSort)));
    }

    @PostMapping("/breed/save")
    public Result<Void> saveBreed(@RequestBody CatBreed breed) {
        if (!StringUtils.hasText(breed.getName())) {
            throw new BizException("请填写品种名称");
        }
        if (breed.getId() == null) {
            breedService.save(breed);
        } else {
            breedService.updateById(breed);
        }
        return Result.success("保存成功", null);
    }

    @DeleteMapping("/breed/{id}")
    public Result<Void> deleteBreed(@PathVariable Long id) {
        long used = catInfoService.count(Wrappers.<CatInfo>lambdaQuery().eq(CatInfo::getBreedId, id));
        if (used > 0) {
            throw new BizException("该品种下还有猫咪档案，不能删除");
        }
        breedService.removeById(id);
        return Result.success("已删除", null);
    }

    // ==================== 领养审核 ====================

    @GetMapping("/adoption/list")
    public Result<PageResult<CatAdoption>> adoptionList(@RequestParam(defaultValue = "1") long page,
                                                        @RequestParam(defaultValue = "8") long size,
                                                        @RequestParam(required = false) Integer status,
                                                        @RequestParam(required = false) String keyword) {
        LambdaQueryWrapper<CatAdoption> qw = Wrappers.<CatAdoption>lambdaQuery()
                .orderByDesc(CatAdoption::getCreateTime);
        if (status != null) {
            qw.eq(CatAdoption::getStatus, status);
        }
        if (StringUtils.hasText(keyword)) {
            qw.and(w -> w.like(CatAdoption::getRealName, keyword)
                    .or().like(CatAdoption::getPhone, keyword));
        }
        Page<CatAdoption> p = adoptionService.page(new Page<>(page, size), qw);
        List<CatAdoption> records = p.getRecords();
        if (!records.isEmpty()) {
            List<Long> catIds = records.stream().map(CatAdoption::getCatId)
                    .distinct().collect(Collectors.toList());
            Map<Long, CatInfo> catMap = catInfoService.listByIds(catIds).stream()
                    .collect(Collectors.toMap(CatInfo::getId, c -> c, (a, b) -> a));
            List<Long> userIds = records.stream().map(CatAdoption::getUserId)
                    .distinct().collect(Collectors.toList());
            Map<Long, SysUser> userMap = userService.listByIds(userIds).stream()
                    .collect(Collectors.toMap(SysUser::getId, u -> u, (a, b) -> a));
            records.forEach(r -> {
                CatInfo c = catMap.get(r.getCatId());
                if (c != null) {
                    r.setCatName(c.getName());
                    r.setCatCover(c.getCover());
                }
                SysUser u = userMap.get(r.getUserId());
                if (u != null) {
                    r.setNickname(u.getNickname());
                }
            });
        }
        return Result.success(PageResult.of(p.getTotal(), records, page, size));
    }

    /**
     * 审核领养申请
     */
    @PutMapping("/adoption/{id}/audit")
    public Result<Void> audit(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        CatAdoption adoption = adoptionService.getById(id);
        if (adoption == null) {
            throw new BizException("申请记录不存在");
        }
        if (adoption.getStatus() != 0) {
            throw new BizException("该申请已处理过");
        }
        Object statusObj = body.get("status");
        Integer status = statusObj == null ? 1 : Integer.valueOf(statusObj.toString());
        CatAdoption update = new CatAdoption();
        update.setId(id);
        update.setStatus(status);
        update.setAuditRemark(body.get("auditRemark") == null ? null : body.get("auditRemark").toString());
        update.setAuditTime(LocalDateTime.now());
        adoptionService.updateById(update);

        CatInfo cat = new CatInfo();
        cat.setId(adoption.getCatId());
        if (status == 1) {
            cat.setStatus(2);
            catInfoService.updateById(cat);
            // 同一只猫咪的其他待审申请自动驳回
            List<CatAdoption> others = adoptionService.list(Wrappers.<CatAdoption>lambdaQuery()
                    .eq(CatAdoption::getCatId, adoption.getCatId())
                    .eq(CatAdoption::getStatus, 0)
                    .ne(CatAdoption::getId, id));
            for (CatAdoption o : others) {
                CatAdoption u = new CatAdoption();
                u.setId(o.getId());
                u.setStatus(2);
                u.setAuditRemark("该猫咪已被其他家庭领养");
                u.setAuditTime(LocalDateTime.now());
                adoptionService.updateById(u);
            }
        } else {
            cat.setStatus(0);
            catInfoService.updateById(cat);
        }
        return Result.success("审核完成", null);
    }

    /**
     * 领养申请统计，用于列表顶部展示
     */
    @GetMapping("/adoption/count")
    public Result<Map<String, Object>> adoptionCount() {
        Map<String, Object> data = new HashMap<>(8);
        data.put("pending", adoptionService.count(Wrappers.<CatAdoption>lambdaQuery()
                .eq(CatAdoption::getStatus, 0)));
        data.put("passed", adoptionService.count(Wrappers.<CatAdoption>lambdaQuery()
                .eq(CatAdoption::getStatus, 1)));
        data.put("rejected", adoptionService.count(Wrappers.<CatAdoption>lambdaQuery()
                .eq(CatAdoption::getStatus, 2)));
        return Result.success(data);
    }
}
