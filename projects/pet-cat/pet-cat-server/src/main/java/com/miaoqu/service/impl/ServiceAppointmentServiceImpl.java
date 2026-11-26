package com.miaoqu.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.miaoqu.entity.ServiceAppointment;
import com.miaoqu.mapper.ServiceAppointmentMapper;
import com.miaoqu.service.ServiceAppointmentService;
import org.springframework.stereotype.Service;

/**
 * 服务预约业务实现类
 */
@Service
public class ServiceAppointmentServiceImpl extends ServiceImpl<ServiceAppointmentMapper, ServiceAppointment> implements ServiceAppointmentService {
}
