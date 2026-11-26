package com.gaokao.controller;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.gaokao.common.R;
import com.gaokao.entity.SysConfig;
import com.gaokao.mapper.SysConfigMapper;
import com.gaokao.security.PublicApi;
import com.gaokao.security.RequireRole;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/** 系统设置：主题（亮/暗）、站点名称等 */
@RestController
@RequestMapping("/api/config")
@RequiredArgsConstructor
public class ConfigController {

    private final SysConfigMapper configMapper;

    @PublicApi
    @GetMapping("/all")
    public R<Map<String, String>> all() {
        Map<String, String> map = new LinkedHashMap<>();
        configMapper.selectList(null).forEach(c -> map.put(c.getConfigKey(), c.getConfigValue()));
        return R.ok(map);
    }

    @RequireRole("ADMIN")
    @PutMapping("/{key}")
    public R<Void> update(@PathVariable String key, @RequestBody Map<String, String> body) {
        SysConfig config = configMapper.selectOne(
                Wrappers.<SysConfig>lambdaQuery().eq(SysConfig::getConfigKey, key));
        String value = body.get("value");
        if (config == null) {
            config = new SysConfig();
            config.setConfigKey(key);
            config.setConfigValue(value);
            configMapper.insert(config);
        } else {
            config.setConfigValue(value);
            configMapper.updateById(config);
        }
        return R.ok("已保存", null);
    }
}
