package com.gaokao.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.gaokao.common.BizException;
import com.gaokao.common.R;
import com.gaokao.entity.Policy;
import com.gaokao.mapper.PolicyMapper;
import com.gaokao.security.PublicApi;
import com.gaokao.security.RequireRole;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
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

import java.util.List;

/** 报考政策：游客可读，管理员可维护 */
@RestController
@RequestMapping("/api/policy")
@RequiredArgsConstructor
public class PolicyController {

    private final PolicyMapper policyMapper;

    @PublicApi
    @GetMapping("/page")
    public R<IPage<Policy>> page(@RequestParam(defaultValue = "1") long current,
                                 @RequestParam(defaultValue = "10") long size,
                                 @RequestParam(required = false) String province,
                                 @RequestParam(required = false) String category,
                                 @RequestParam(required = false) String keyword) {
        var wrapper = Wrappers.<Policy>lambdaQuery().orderByDesc(Policy::getId);
        if (StringUtils.hasText(province)) {
            wrapper.and(w -> w.eq(Policy::getProvince, province).or().isNull(Policy::getProvince));
        }
        if (StringUtils.hasText(category)) {
            wrapper.eq(Policy::getCategory, category);
        }
        if (StringUtils.hasText(keyword)) {
            wrapper.like(Policy::getTitle, keyword.trim());
        }
        return R.ok(policyMapper.selectPage(new Page<>(current, size), wrapper));
    }

    @PublicApi
    @GetMapping("/provinces")
    public R<List<String>> provinces() {
        List<Policy> all = policyMapper.selectList(Wrappers.<Policy>lambdaQuery()
                .isNotNull(Policy::getProvince));
        return R.ok(all.stream()
                .map(Policy::getProvince)
                .filter(p -> p != null && !p.isBlank())
                .distinct().sorted().toList());
    }

    @PublicApi
    @GetMapping("/{id}")
    public R<Policy> detail(@PathVariable Long id) {
        Policy p = policyMapper.selectById(id);
        if (p == null) {
            throw BizException.notFound("政策不存在");
        }
        return R.ok(p);
    }

    @PostMapping
    @RequireRole("ADMIN")
    public R<Policy> create(@Valid @RequestBody Policy policy) {
        policy.setId(null);
        if (policy.getStatus() == null) {
            policy.setStatus(1);
        }
        policyMapper.insert(policy);
        return R.ok("新增成功", policy);
    }

    @PutMapping("/{id}")
    @RequireRole("ADMIN")
    public R<Policy> update(@PathVariable Long id, @Valid @RequestBody Policy policy) {
        policy.setId(id);
        policyMapper.updateById(policy);
        return R.ok("保存成功", policyMapper.selectById(id));
    }

    @DeleteMapping("/{id}")
    @RequireRole("ADMIN")
    public R<Void> delete(@PathVariable Long id) {
        policyMapper.deleteById(id);
        return R.ok("已删除", null);
    }
}
