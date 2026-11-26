package com.smv.sales.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.smv.sales.common.BizException;
import com.smv.sales.common.PageResult;
import com.smv.sales.dto.OrderCreateDTO;
import com.smv.sales.dto.OrderQueryDTO;
import com.smv.sales.entity.*;
import com.smv.sales.mapper.*;
import com.smv.sales.service.OrderService;
import com.smv.sales.vo.OrderVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 订单服务实现
 */
@Service
@RequiredArgsConstructor
public class OrderServiceImpl extends ServiceImpl<OrdersMapper, Orders> implements OrderService {

    private final OrderItemMapper orderItemMapper;
    private final ProductMapper productMapper;
    private final SysUserMapper sysUserMapper;
    private final CartMapper cartMapper;
    private final StockLogMapper stockLogMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(Long userId, OrderCreateDTO dto) {
        if (dto.getItems() == null || dto.getItems().isEmpty()) {
            throw new BizException("请选择要购买的商品");
        }
        BigDecimal total = BigDecimal.ZERO;
        List<OrderItem> items = new ArrayList<>();

        for (OrderCreateDTO.OrderProductDTO item : dto.getItems()) {
            Product p = productMapper.selectById(item.getProductId());
            if (p == null || p.getStatus() == 0) {
                throw new BizException("商品已下架，请重新选择");
            }
            int quantity = item.getQuantity() == null ? 1 : item.getQuantity();
            if (p.getStock() < quantity) {
                throw new BizException("商品「" + p.getName() + "」库存不足，仅剩 " + p.getStock() + " 件");
            }
            OrderItem oi = new OrderItem();
            oi.setProductId(p.getId());
            oi.setProductName(p.getName());
            oi.setProductImage(p.getImage());
            oi.setPrice(p.getPrice());
            oi.setQuantity(quantity);
            oi.setSubtotal(p.getPrice().multiply(BigDecimal.valueOf(quantity)));
            items.add(oi);
            total = total.add(oi.getSubtotal());
        }

        SysUser user = sysUserMapper.selectById(userId);
        BigDecimal discount = calcDiscount(user, total);
        BigDecimal freight = total.compareTo(new BigDecimal("99")) >= 0 ? BigDecimal.ZERO : new BigDecimal("6.00");
        BigDecimal payAmount = total.subtract(discount).add(freight);

        Orders order = new Orders();
        order.setOrderNo(generateOrderNo());
        order.setUserId(userId);
        order.setTotalAmount(total);
        order.setDiscountAmount(discount);
        order.setFreight(freight);
        order.setPayAmount(payAmount);
        order.setStatus(0);
        order.setPayType(dto.getPayType() == null ? 1 : dto.getPayType());
        order.setReceiverName(dto.getReceiverName());
        order.setReceiverPhone(dto.getReceiverPhone());
        order.setReceiverAddress(dto.getReceiverAddress());
        order.setRemark(dto.getRemark());
        order.setCreateTime(LocalDateTime.now());
        this.save(order);

        for (OrderItem oi : items) {
            oi.setOrderId(order.getId());
            orderItemMapper.insert(oi);

            Product p = productMapper.selectById(oi.getProductId());
            int before = p.getStock();
            p.setStock(before - oi.getQuantity());
            p.setSales((p.getSales() == null ? 0 : p.getSales()) + oi.getQuantity());
            productMapper.updateById(p);

            StockLog log = new StockLog();
            log.setProductId(p.getId());
            log.setProductName(p.getName());
            log.setType(2);
            log.setQuantity(oi.getQuantity());
            log.setBeforeStock(before);
            log.setAfterStock(p.getStock());
            log.setOperator(user == null ? "会员" : user.getRealName());
            log.setRemark("订单 " + order.getOrderNo() + " 销售出库");
            log.setCreateTime(LocalDateTime.now());
            stockLogMapper.insert(log);
        }

        cartMapper.delete(Wrappers.<Cart>lambdaQuery()
                .eq(Cart::getUserId, userId)
                .in(Cart::getProductId, items.stream().map(OrderItem::getProductId).toList()));

        return order.getId();
    }

    private BigDecimal calcDiscount(SysUser user, BigDecimal total) {
        if (user == null || user.getPoints() == null) {
            return BigDecimal.ZERO;
        }
        int points = user.getPoints();
        if (points >= 5000) {
            return total.multiply(new BigDecimal("0.05")).setScale(2, java.math.RoundingMode.HALF_UP);
        }
        if (points >= 2000) {
            return total.multiply(new BigDecimal("0.03")).setScale(2, java.math.RoundingMode.HALF_UP);
        }
        if (points >= 500) {
            return total.multiply(new BigDecimal("0.02")).setScale(2, java.math.RoundingMode.HALF_UP);
        }
        return BigDecimal.ZERO;
    }

    private String generateOrderNo() {
        return "SM" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + ThreadLocalRandom.current().nextInt(1000, 9999);
    }

    @Override
    public PageResult<OrderVO> pageMy(Long userId, OrderQueryDTO query) {
        LambdaQueryWrapper<Orders> wrapper = Wrappers.<Orders>lambdaQuery()
                .eq(Orders::getUserId, userId);
        if (query.getStatus() != null) {
            wrapper.eq(Orders::getStatus, query.getStatus());
        }
        if (StringUtils.hasText(query.getKeyword())) {
            wrapper.and(w -> w.like(Orders::getOrderNo, query.getKeyword()));
        }
        wrapper.orderByDesc(Orders::getId);
        Page<Orders> page = this.page(new Page<>(query.getPageNum(), query.getPageSize()), wrapper);
        return new PageResult<>(page.getTotal(), convert(page.getRecords()));
    }

    @Override
    public PageResult<OrderVO> pageAll(OrderQueryDTO query) {
        LambdaQueryWrapper<Orders> wrapper = Wrappers.lambdaQuery();
        if (query.getStatus() != null) {
            wrapper.eq(Orders::getStatus, query.getStatus());
        }
        if (StringUtils.hasText(query.getKeyword())) {
            wrapper.and(w -> w.like(Orders::getOrderNo, query.getKeyword()));
        }
        if (StringUtils.hasText(query.getStartDate())) {
            wrapper.ge(Orders::getCreateTime, query.getStartDate() + " 00:00:00");
        }
        if (StringUtils.hasText(query.getEndDate())) {
            wrapper.le(Orders::getCreateTime, query.getEndDate() + " 23:59:59");
        }
        wrapper.orderByDesc(Orders::getId);
        Page<Orders> page = this.page(new Page<>(query.getPageNum(), query.getPageSize()), wrapper);
        return new PageResult<>(page.getTotal(), convert(page.getRecords()));
    }

    private List<OrderVO> convert(List<Orders> records) {
        List<OrderVO> list = new ArrayList<>();
        for (Orders o : records) {
            OrderVO vo = new OrderVO();
            vo.setId(o.getId());
            vo.setOrderNo(o.getOrderNo());
            vo.setUserId(o.getUserId());
            vo.setTotalAmount(o.getTotalAmount());
            vo.setPayAmount(o.getPayAmount());
            vo.setStatus(o.getStatus());
            vo.setPayType(o.getPayType());
            vo.setReceiverName(o.getReceiverName());
            vo.setReceiverPhone(o.getReceiverPhone());
            vo.setReceiverAddress(o.getReceiverAddress());
            vo.setRemark(o.getRemark());
            vo.setCreateTime(o.getCreateTime());
            vo.setPayTime(o.getPayTime());
            vo.setDeliveryTime(o.getDeliveryTime());
            vo.setFinishTime(o.getFinishTime());
            SysUser u = sysUserMapper.selectById(o.getUserId());
            vo.setUsername(u == null ? "-" : u.getUsername());
            vo.setItems(orderItemMapper.selectList(Wrappers.<OrderItem>lambdaQuery()
                    .eq(OrderItem::getOrderId, o.getId())));
            list.add(vo);
        }
        return list;
    }

    @Override
    public OrderVO detail(Long orderId, Long userId) {
        Orders o = this.getById(orderId);
        if (o == null) {
            throw new BizException("订单不存在");
        }
        if (userId != null && !o.getUserId().equals(userId) && !"admin".equals(com.smv.sales.common.UserContext.role())) {
            throw new BizException("无权查看该订单");
        }
        List<OrderVO> list = convert(List.of(o));
        return list.get(0);
    }

    @Override
    public void pay(Long orderId, Long userId, Integer payType) {
        Orders o = this.getById(orderId);
        if (o == null || !o.getUserId().equals(userId)) {
            throw new BizException("订单不存在");
        }
        if (o.getStatus() != 0) {
            throw new BizException("订单状态不允许支付");
        }
        o.setStatus(1);
        o.setPayType(payType == null ? o.getPayType() : payType);
        o.setPayTime(LocalDateTime.now());
        this.updateById(o);

        SysUser user = sysUserMapper.selectById(userId);
        if (user != null) {
            int add = o.getPayAmount().intValue();
            user.setPoints((user.getPoints() == null ? 0 : user.getPoints()) + add);
            int points = user.getPoints();
            if (points >= 5000) {
                user.setMemberLevel("钻石会员");
            } else if (points >= 2000) {
                user.setMemberLevel("金卡会员");
            } else if (points >= 500) {
                user.setMemberLevel("银卡会员");
            } else {
                user.setMemberLevel("普通会员");
            }
            sysUserMapper.updateById(user);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancel(Long orderId, Long userId) {
        Orders o = this.getById(orderId);
        if (o == null || !o.getUserId().equals(userId)) {
            throw new BizException("订单不存在");
        }
        if (o.getStatus() != 0 && o.getStatus() != 1) {
            throw new BizException("当前状态不允许取消");
        }
        rollbackStock(o, "会员取消订单");
        o.setStatus(4);
        this.updateById(o);
    }

    private void rollbackStock(Orders o, String remark) {
        List<OrderItem> items = orderItemMapper.selectList(Wrappers.<OrderItem>lambdaQuery()
                .eq(OrderItem::getOrderId, o.getId()));
        for (OrderItem item : items) {
            Product p = productMapper.selectById(item.getProductId());
            if (p == null) {
                continue;
            }
            int before = p.getStock();
            p.setStock(before + item.getQuantity());
            p.setSales(Math.max(0, (p.getSales() == null ? 0 : p.getSales()) - item.getQuantity()));
            productMapper.updateById(p);

            StockLog log = new StockLog();
            log.setProductId(p.getId());
            log.setProductName(p.getName());
            log.setType(4);
            log.setQuantity(item.getQuantity());
            log.setBeforeStock(before);
            log.setAfterStock(p.getStock());
            log.setOperator("系统");
            log.setRemark(remark + "，订单号 " + o.getOrderNo());
            log.setCreateTime(LocalDateTime.now());
            stockLogMapper.insert(log);
        }
    }

    @Override
    public void confirm(Long orderId, Long userId) {
        Orders o = this.getById(orderId);
        if (o == null || !o.getUserId().equals(userId)) {
            throw new BizException("订单不存在");
        }
        if (o.getStatus() != 2) {
            throw new BizException("订单尚未发货");
        }
        o.setStatus(3);
        o.setFinishTime(LocalDateTime.now());
        this.updateById(o);
    }

    @Override
    public void deliver(Long orderId, String operator) {
        Orders o = this.getById(orderId);
        if (o == null) {
            throw new BizException("订单不存在");
        }
        if (o.getStatus() != 1) {
            throw new BizException("仅待发货订单可以发货");
        }
        o.setStatus(2);
        o.setDeliveryTime(LocalDateTime.now());
        this.updateById(o);
    }

    @Override
    public void adminCancel(Long orderId, String reason) {
        Orders o = this.getById(orderId);
        if (o == null) {
            throw new BizException("订单不存在");
        }
        if (o.getStatus() == 3) {
            throw new BizException("已完成订单不能取消");
        }
        if (o.getStatus() != 4) {
            rollbackStock(o, StringUtils.hasText(reason) ? reason : "管理员取消订单");
        }
        o.setStatus(4);
        this.updateById(o);
    }

    @Override
    public long countByStatus(Long userId, Integer status) {
        return this.count(Wrappers.<Orders>lambdaQuery()
                .eq(userId != null, Orders::getUserId, userId)
                .eq(status != null, Orders::getStatus, status));
    }
}
