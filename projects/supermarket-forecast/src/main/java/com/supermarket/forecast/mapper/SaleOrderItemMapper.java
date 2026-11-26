package com.supermarket.forecast.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.supermarket.forecast.entity.SaleOrderItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface SaleOrderItemMapper extends BaseMapper<SaleOrderItem> {

    @Select("SELECT p.product_name AS name, oi.qty AS qty, oi.unit_price AS unitPrice, oi.amount AS amount "
            + "FROM sale_order_item oi JOIN product p ON oi.product_id = p.id WHERE oi.order_id = #{orderId}")
    List<Map<String, Object>> selectByOrderId(@Param("orderId") Long orderId);
}
