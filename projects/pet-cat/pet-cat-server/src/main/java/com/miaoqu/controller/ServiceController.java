package com.miaoqu.controller;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.miaoqu.common.BizException;
import com.miaoqu.common.Result;
import com.miaoqu.entity.ServiceItem;
import com.miaoqu.service.ServiceItemService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 洗护、寄养等服务项目浏览接口
 */
@RestController
@RequestMapping("/api/service")
public class ServiceController {

    @Autowired
    private ServiceItemService serviceItemService;

    @GetMapping("/list")
    public Result<List<ServiceItem>> list(@RequestParam(required = false) Integer type) {
        return Result.success(serviceItemService.list(Wrappers.<ServiceItem>lambdaQuery()
                .eq(ServiceItem::getStatus, 1)
                .eq(type != null, ServiceItem::getType, type)
                .orderByAsc(ServiceItem::getId)));
    }

    @GetMapping("/detail/{id}")
    public Result<ServiceItem> detail(@PathVariable Long id) {
        ServiceItem item = serviceItemService.getById(id);
        if (item == null) {
            throw new BizException("服务项目不存在");
        }
        return Result.success(item);
    }
}
