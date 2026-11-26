package com.miaoqu.controller;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.miaoqu.common.BizException;
import com.miaoqu.common.PageResult;
import com.miaoqu.common.Result;
import com.miaoqu.entity.CatAdoption;
import com.miaoqu.entity.CatInfo;
import com.miaoqu.entity.SysUser;
import com.miaoqu.service.CatAdoptionService;
import com.miaoqu.service.CatInfoService;
import com.miaoqu.service.SysUserService;
import com.miaoqu.util.UserContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 领养申请接口
 */
@RestController
@RequestMapping("/api/adoption")
public class AdoptionController {

    @Autowired
    private CatAdoptionService adoptionService;

    @Autowired
    private CatInfoService catInfoService;

    @Autowired
    private SysUserService userService;

    /**
     * 提交领养申请
     */
    @PostMapping("/apply")
    public Result<Void> apply(@RequestBody CatAdoption body) {
        Long userId = UserContext.userId();
        if (body.getCatId() == null) {
            throw new BizException("请选择要领养的猫咪");
        }
        if (!StringUtils.hasText(body.getRealName()) || !StringUtils.hasText(body.getPhone())) {
            throw new BizException("请填写姓名和联系电话");
        }
        CatInfo cat = catInfoService.getById(body.getCatId());
        if (cat == null) {
            throw new BizException("猫咪信息不存在");
        }
        if (cat.getStatus() != null && cat.getStatus() == 2) {
            throw new BizException("这只猫咪已经有家了，看看其他小家伙吧");
        }
        long pending = adoptionService.count(Wrappers.<CatAdoption>lambdaQuery()
                .eq(CatAdoption::getCatId, body.getCatId())
                .eq(CatAdoption::getUserId, userId)
                .eq(CatAdoption::getStatus, 0));
        if (pending > 0) {
            throw new BizException("你已提交过申请，请耐心等待审核");
        }
        body.setId(null);
        body.setUserId(userId);
        body.setStatus(0);
        body.setAuditRemark(null);
        body.setAuditTime(null);
        body.setCreateTime(LocalDateTime.now());
        adoptionService.save(body);
        // 猫咪进入审核中状态
        CatInfo update = new CatInfo();
        update.setId(cat.getId());
        update.setStatus(1);
        catInfoService.updateById(update);
        return Result.success("申请已提交，工作人员会尽快与你联系", null);
    }

    /**
     * 我的领养申请
     */
    @GetMapping("/my")
    public Result<PageResult<CatAdoption>> my(@RequestParam(defaultValue = "1") long page,
                                              @RequestParam(defaultValue = "10") long size) {
        Page<CatAdoption> p = adoptionService.page(new Page<>(page, size),
                Wrappers.<CatAdoption>lambdaQuery()
                        .eq(CatAdoption::getUserId, UserContext.userId())
                        .orderByDesc(CatAdoption::getCreateTime));
        List<CatAdoption> records = p.getRecords();
        if (!records.isEmpty()) {
            List<Long> ids = records.stream().map(CatAdoption::getCatId).distinct().collect(Collectors.toList());
            Map<Long, CatInfo> map = catInfoService.listByIds(ids).stream()
                    .collect(Collectors.toMap(CatInfo::getId, c -> c, (a, b) -> a));
            records.forEach(r -> {
                CatInfo c = map.get(r.getCatId());
                if (c != null) {
                    r.setCatName(c.getName());
                    r.setCatCover(c.getCover());
                }
            });
        }
        return Result.success(PageResult.of(p.getTotal(), records, page, size));
    }

    /**
     * 取消申请
     */
    @PutMapping("/{id}/cancel")
    public Result<Void> cancel(@PathVariable Long id) {
        CatAdoption adoption = adoptionService.getById(id);
        if (adoption == null) {
            throw new BizException("申请记录不存在");
        }
        if (!adoption.getUserId().equals(UserContext.userId())) {
            throw new BizException("无权操作该申请");
        }
        if (adoption.getStatus() != 0 && adoption.getStatus() != 1) {
            throw new BizException("当前状态不允许取消");
        }
        CatAdoption update = new CatAdoption();
        update.setId(id);
        update.setStatus(3);
        adoptionService.updateById(update);
        // 猫咪回到待领养状态
        CatInfo cat = catInfoService.getById(adoption.getCatId());
        if (cat != null && cat.getStatus() != null && cat.getStatus() == 1) {
            CatInfo catUpdate = new CatInfo();
            catUpdate.setId(cat.getId());
            catUpdate.setStatus(0);
            catInfoService.updateById(catUpdate);
        }
        return Result.success("已取消申请", null);
    }

    /**
     * 申请详情
     */
    @GetMapping("/detail/{id}")
    public Result<CatAdoption> detail(@PathVariable Long id) {
        CatAdoption adoption = adoptionService.getById(id);
        if (adoption == null) {
            throw new BizException("申请记录不存在");
        }
        if (!adoption.getUserId().equals(UserContext.userId())) {
            throw new BizException("无权查看该申请");
        }
        CatInfo cat = catInfoService.getById(adoption.getCatId());
        if (cat != null) {
            adoption.setCatName(cat.getName());
            adoption.setCatCover(cat.getCover());
        }
        SysUser user = userService.getById(adoption.getUserId());
        if (user != null) {
            adoption.setNickname(user.getNickname());
        }
        return Result.success(adoption);
    }
}
