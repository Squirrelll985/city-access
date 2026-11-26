package com.caijinxian.homeservice.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.caijinxian.homeservice.common.ApiResponse;
import com.caijinxian.homeservice.entity.ServiceItem;
import com.caijinxian.homeservice.mapper.ServiceItemMapper;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 服务目录（公开接口）。
 */
@RestController
@RequestMapping("/services")
public class ServiceController {

    private final ServiceItemMapper serviceItemMapper;

    public ServiceController(ServiceItemMapper serviceItemMapper) {
        this.serviceItemMapper = serviceItemMapper;
    }

    @GetMapping
    public ApiResponse<?> list() {
        List<ServiceItem> items = serviceItemMapper.selectList(
                new QueryWrapper<ServiceItem>().eq("status", 1).orderByAsc("id"));
        return ApiResponse.ok(items);
    }
}
