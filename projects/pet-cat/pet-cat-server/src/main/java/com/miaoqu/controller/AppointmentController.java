package com.miaoqu.controller;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.miaoqu.common.BizException;
import com.miaoqu.common.PageResult;
import com.miaoqu.common.Result;
import com.miaoqu.entity.ServiceAppointment;
import com.miaoqu.entity.ServiceItem;
import com.miaoqu.service.ServiceAppointmentService;
import com.miaoqu.service.ServiceItemService;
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
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.Collectors;

/**
 * 服务预约接口
 */
@RestController
@RequestMapping("/api/appointment")
public class AppointmentController {

    @Autowired
    private ServiceAppointmentService appointmentService;

    @Autowired
    private ServiceItemService serviceItemService;

    /**
     * 提交预约
     */
    @PostMapping("/create")
    public Result<Void> create(@RequestBody ServiceAppointment body) {
        if (body.getServiceId() == null) {
            throw new BizException("请选择服务项目");
        }
        if (body.getAppointDate() == null || !StringUtils.hasText(body.getAppointTime())) {
            throw new BizException("请选择上门或到店的时间");
        }
        if (!StringUtils.hasText(body.getPhone())) {
            throw new BizException("请填写联系电话");
        }
        ServiceItem item = serviceItemService.getById(body.getServiceId());
        if (item == null || item.getStatus() == 0) {
            throw new BizException("该服务暂不可预约");
        }
        body.setId(null);
        body.setUserId(UserContext.userId());
        body.setOrderNo(generateNo());
        body.setPrice(item.getPrice());
        body.setStatus(0);
        body.setPetType(StringUtils.hasText(body.getPetType()) ? body.getPetType() : "猫咪");
        body.setCreateTime(LocalDateTime.now());
        appointmentService.save(body);
        return Result.success("预约成功，工作人员会电话与你确认", null);
    }

    /**
     * 我的预约
     */
    @GetMapping("/my")
    public Result<PageResult<ServiceAppointment>> my(@RequestParam(defaultValue = "1") long page,
                                                     @RequestParam(defaultValue = "10") long size) {
        Page<ServiceAppointment> p = appointmentService.page(new Page<>(page, size),
                Wrappers.<ServiceAppointment>lambdaQuery()
                        .eq(ServiceAppointment::getUserId, UserContext.userId())
                        .orderByDesc(ServiceAppointment::getCreateTime));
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
     * 取消预约
     */
    @PutMapping("/{id}/cancel")
    public Result<Void> cancel(@PathVariable Long id) {
        ServiceAppointment appointment = appointmentService.getById(id);
        if (appointment == null || !appointment.getUserId().equals(UserContext.userId())) {
            throw new BizException("预约记录不存在");
        }
        if (appointment.getStatus() != 0 && appointment.getStatus() != 1) {
            throw new BizException("当前状态不允许取消");
        }
        ServiceAppointment update = new ServiceAppointment();
        update.setId(id);
        update.setStatus(3);
        appointmentService.updateById(update);
        return Result.success("预约已取消", null);
    }

    private String generateNo() {
        String time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        return "YY" + time + (new Random().nextInt(900) + 100);
    }
}
