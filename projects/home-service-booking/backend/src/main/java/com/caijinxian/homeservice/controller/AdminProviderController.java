package com.caijinxian.homeservice.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.caijinxian.homeservice.common.ApiResponse;
import com.caijinxian.homeservice.common.BizException;
import com.caijinxian.homeservice.entity.Provider;
import com.caijinxian.homeservice.entity.ServiceOrder;
import com.caijinxian.homeservice.mapper.ProviderMapper;
import com.caijinxian.homeservice.mapper.ServiceOrderMapper;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 管理员对服务人员的增删改查与启用/停用管理。
 */
@RestController
@RequestMapping("/admin/providers")
public class AdminProviderController {

    private final ProviderMapper providerMapper;
    private final ServiceOrderMapper orderMapper;

    public AdminProviderController(ProviderMapper providerMapper, ServiceOrderMapper orderMapper) {
        this.providerMapper = providerMapper;
        this.orderMapper = orderMapper;
    }

    /** 服务人员列表，支持姓名/电话/技能/区域关键字和可用状态筛选。 */
    @GetMapping
    public ApiResponse<?> list(@RequestParam(required = false) String keyword,
                               @RequestParam(required = false) Integer available) {
        QueryWrapper<Provider> wrapper = new QueryWrapper<Provider>();
        if (StringUtils.hasText(keyword)) {
            String value = keyword.trim();
            wrapper.and(w -> w.like("name", value)
                    .or().like("phone", value)
                    .or().like("skill_tags", value)
                    .or().like("service_area", value));
        }
        if (available != null) {
            wrapper.eq("available", available);
        }
        wrapper.orderByDesc("available").orderByDesc("rating").orderByAsc("id");
        List<Provider> providers = providerMapper.selectList(wrapper);
        fillOrderCount(providers);
        return ApiResponse.ok(providers);
    }

    @PostMapping
    public ApiResponse<?> create(@RequestBody Provider provider) {
        provider.setId(null);
        normalize(provider);
        providerMapper.insert(provider);
        return ApiResponse.ok(provider);
    }

    @PutMapping("/{id}")
    public ApiResponse<?> update(@PathVariable Long id, @RequestBody Provider payload) {
        Provider provider = providerMapper.selectById(id);
        if (provider == null) {
            return ApiResponse.fail("服务人员不存在");
        }
        if (payload.getName() != null) {
            provider.setName(payload.getName());
        }
        if (payload.getPhone() != null) {
            provider.setPhone(payload.getPhone());
        }
        if (payload.getSkillTags() != null) {
            provider.setSkillTags(payload.getSkillTags());
        }
        if (payload.getServiceArea() != null) {
            provider.setServiceArea(payload.getServiceArea());
        }
        if (payload.getAvatar() != null) {
            provider.setAvatar(payload.getAvatar());
        }
        if (payload.getRating() != null) {
            provider.setRating(payload.getRating());
        }
        if (payload.getCompletedCount() != null) {
            provider.setCompletedCount(payload.getCompletedCount());
        }
        if (payload.getAvailable() != null) {
            provider.setAvailable(payload.getAvailable());
        }
        normalize(provider);
        providerMapper.updateById(provider);
        fillOrderCount(java.util.Collections.singletonList(provider));
        return ApiResponse.ok(provider);
    }

    /** 启用或停用服务人员。 */
    @PatchMapping("/{id}/availability")
    public ApiResponse<?> availability(@PathVariable Long id, @RequestParam Integer available) {
        if (available == null || (available != 0 && available != 1)) {
            return ApiResponse.fail("可用状态只能是 0 或 1");
        }
        Provider provider = providerMapper.selectById(id);
        if (provider == null) {
            return ApiResponse.fail("服务人员不存在");
        }
        provider.setAvailable(available);
        providerMapper.updateById(provider);
        return ApiResponse.ok(provider);
    }

    /** 删除服务人员：存在关联订单时拒绝删除，避免历史订单失去关联信息。 */
    @DeleteMapping("/{id}")
    public ApiResponse<?> delete(@PathVariable Long id) {
        Provider provider = providerMapper.selectById(id);
        if (provider == null) {
            return ApiResponse.fail("服务人员不存在");
        }
        Long related = orderMapper.selectCount(
                new QueryWrapper<ServiceOrder>().eq("provider_id", id));
        if (related != null && related > 0) {
            return ApiResponse.fail("该服务人员存在关联订单，不能删除，可将其设为停用");
        }
        providerMapper.deleteById(id);
        return ApiResponse.ok(Boolean.TRUE);
    }

    private void normalize(Provider provider) {
        if (!StringUtils.hasText(provider.getName())) {
            throw new BizException("请填写服务人员姓名");
        }
        provider.setName(provider.getName().trim());
        if (provider.getName().length() > 50) {
            throw new BizException("姓名不能超过 50 个字符");
        }
        if (!StringUtils.hasText(provider.getPhone())) {
            throw new BizException("请填写联系电话");
        }
        provider.setPhone(provider.getPhone().trim());
        if (!provider.getPhone().matches("^[0-9-]{6,20}$")) {
            throw new BizException("联系电话格式不正确");
        }
        if (provider.getSkillTags() != null) {
            provider.setSkillTags(provider.getSkillTags().trim());
        }
        if (provider.getServiceArea() != null) {
            provider.setServiceArea(provider.getServiceArea().trim());
        }
        if (provider.getRating() == null) {
            provider.setRating(new BigDecimal("5.00"));
        }
        if (provider.getRating().compareTo(BigDecimal.ZERO) < 0
                || provider.getRating().compareTo(new BigDecimal("5.00")) > 0) {
            throw new BizException("评分需要在 0 到 5 之间");
        }
        if (provider.getCompletedCount() == null || provider.getCompletedCount() < 0) {
            provider.setCompletedCount(0);
        }
        if (provider.getAvailable() == null) {
            provider.setAvailable(1);
        }
        if (provider.getAvailable() != 0 && provider.getAvailable() != 1) {
            throw new BizException("可用状态只能是 0 或 1");
        }
    }

    private void fillOrderCount(List<Provider> providers) {
        if (providers == null || providers.isEmpty()) {
            return;
        }
        Map<Long, Integer> counts = new HashMap<Long, Integer>();
        for (ServiceOrder order : orderMapper.selectList(null)) {
            if (order.getProviderId() == null) {
                continue;
            }
            Integer current = counts.get(order.getProviderId());
            counts.put(order.getProviderId(), current == null ? 1 : current + 1);
        }
        for (Provider provider : providers) {
            Integer count = counts.get(provider.getId());
            provider.setOrderCount(count == null ? 0 : count);
        }
    }
}
