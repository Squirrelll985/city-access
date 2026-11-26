package com.example.cloudmall.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.cloudmall.entity.Order;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public interface OrderMapper extends BaseMapper<Order> {

    @Select("select ifnull(sum(pay_amount),0) from oms_order where status in (1,2,3) and pay_time >= #{start}")
    BigDecimal sumPaidSince(@Param("start") LocalDateTime start);

    @Select("select count(*) from oms_order where create_time >= #{start}")
    long countCreatedSince(@Param("start") LocalDateTime start);

    @Select("select count(*) from oms_order where status = #{status}")
    long countByStatus(@Param("status") int status);

    @Select("select date_format(pay_time,'%Y-%m-%d') as day, ifnull(sum(pay_amount),0) as amount, count(*) as orders " +
            "from oms_order where status in (1,2,3) and pay_time >= #{start} " +
            "group by date_format(pay_time,'%Y-%m-%d') order by day")
    List<Map<String, Object>> dailyTrend(@Param("start") LocalDateTime start);
}
