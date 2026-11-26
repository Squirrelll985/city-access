package com.miaoqu.controller.admin;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.miaoqu.common.BizException;
import com.miaoqu.common.PageResult;
import com.miaoqu.common.Result;
import com.miaoqu.entity.ServiceAppointment;
import com.miaoqu.entity.ServiceItem;
import com.miaoqu.service.ServiceAppointmentService;
import com.miaoqu.service.ServiceItemService;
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

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 后台服务项目管理与预约处理接口
 */
@RestController
@RequestMapping("/api/admin")
public class AdminServiceController {

    @Autowired
    private ServiceItemService serviceItemService;

    @Autowired
    private ServiceAppointmentService appointmentService;

    // ==================== 服务项目 ====================

    @GetMapping("/service/list")
    public Result<PageResult<ServiceItem>> serviceList(@RequestParam(defaultValue = "1") long page,
                                                       @RequestParam(defaultValue = "10") long size,
                                                       @RequestParam(required = false) String keyword,
                                                       @RequestParam(required = false) Integer type) {
        LambdaQueryWrapper<ServiceItem> qw = Wrappers.<ServiceItem>lambdaQuery()
                .orderByAsc(ServiceItem::getId);
        if (StringUtils.hasText(keyword)) {
            qw.like(ServiceItem::getName, keyword);
        }
        if (type != null) {
            qw.eq(ServiceItem::getType, type);
        }
        Page<ServiceItem> p = serviceItemService.page(new Page<>(page, size), qw);
        return Result.success(PageResult.of(p.getTotal(), p.getRecords(), page, size));
    }

    @PostMapping("/service/save")
    public Result<Void> saveService(@RequestBody ServiceItem item) {
        if (!StringUtils.hasText(item.getName())) {
            throw new BizException("请填写服务名称");
        }
        if (item.getPrice() == null) {
            throw new BizException("请填写服务价格");
        }
        if (item.getId() == null) {
            if (item.getStatus() == null) {
                item.setStatus(1);
            }
            serviceItemService.save(item);
        } else {
            serviceItemService.updateById(item);
        }
        return Result.success("保存成功", null);
    }

    @DeleteMapping("/service/{id}")
    public Result<Void> deleteService(@PathVariable Long id) {
        serviceItemService.removeById(id);
        return Result.success("已删除", null);
    }

    // ==================== 预约 ====================

    @GetMapping("/appointment/list")
    public Result<PageResult<ServiceAppointment>> appointmentList(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "8") long size,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String keyword) {
        LambdaQueryWrapper<ServiceAppointment> qw = Wrappers.<ServiceAppointment>lambdaQuery()
                .orderByDesc(ServiceAppointment::getCreateTime);
        if (status != null) {
            qw.eq(ServiceAppointment::getStatus, status);
        }
        if (StringUtils.hasText(keyword)) {
            qw.and(w -> w.like(ServiceAppointment::getPetName, keyword)
                    .or().like(ServiceAppointment::getPhone, keyword)
                    .or().like(ServiceAppointment::getOrderNo, keyword));
        }
        Page<ServiceAppointment> p = appointmentService.page(new Page<>(page, size), qw);
        List<ServiceAppointment> records = p.getRecords();
        if (!records.isEmpty()) {
            List<Long> ids = records.stream().map(ServiceAppointment::getServiceId)
                    .distinct().collect(Collectors.toList());
            Map<Long, ServiceItem> map = serviceItemService.listByIds(ids).stream()
                    .collect(Collectors.toMap(ServiceItem::getId, s -> s, (a, b) -> a));
            records.forEach(r -> {
                ServiceItem s = map.get(r.getServiceId());
                if (s != null) {
                    r.setServiceName(s.getName());
                    r.setServiceCover(s.getCover());
                }
            });
        }
        return Result.success(PageResult.of(p.getTotal(), records, page, size));
    }

    /**
     * 处理预约：1 确认，2 完成，3 取消
     */
    @PutMapping("/appointment/{id}/status")
    public Result<Void> handleAppointment(@PathVariable Long id, @RequestParam Integer status) {
        ServiceAppointment appointment = appointmentService.getById(id);
        if (appointment == null) {
            throw new BizException("预约记录不存在");
        }
        ServiceAppointment update = new ServiceAppointment();
        update.setId(id);
        update.setStatus(status);
        appointmentService.updateById(update);
        return Result.success("操作成功", null);
    }
}
