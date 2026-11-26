package com.smv.sales.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.smv.sales.common.PageResult;
import com.smv.sales.dto.OrderCreateDTO;
import com.smv.sales.dto.OrderQueryDTO;
import com.smv.sales.entity.Orders;
import com.smv.sales.vo.OrderVO;

/**
 * 订单服务
 */
public interface OrderService extends IService<Orders> {

    Long create(Long userId, OrderCreateDTO dto);

    PageResult<OrderVO> pageMy(Long userId, OrderQueryDTO query);

    PageResult<OrderVO> pageAll(OrderQueryDTO query);

    OrderVO detail(Long orderId, Long userId);

    void pay(Long orderId, Long userId, Integer payType);

    void cancel(Long orderId, Long userId);

    void confirm(Long orderId, Long userId);

    void deliver(Long orderId, String operator);

    void adminCancel(Long orderId, String reason);

    long countByStatus(Long userId, Integer status);
}
