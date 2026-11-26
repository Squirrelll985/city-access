package com.miaoqu.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.miaoqu.entity.ServiceAppointment;
import org.apache.ibatis.annotations.Mapper;

/**
 * 服务预约数据访问接口
 */
@Mapper
public interface ServiceAppointmentMapper extends BaseMapper<ServiceAppointment> {
}
