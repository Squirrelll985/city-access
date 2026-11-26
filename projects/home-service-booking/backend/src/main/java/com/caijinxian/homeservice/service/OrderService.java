package com.caijinxian.homeservice.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.caijinxian.homeservice.common.BizException;
import com.caijinxian.homeservice.entity.Provider;
import com.caijinxian.homeservice.entity.Review;
import com.caijinxian.homeservice.entity.ServiceItem;
import com.caijinxian.homeservice.entity.ServiceOrder;
import com.caijinxian.homeservice.mapper.ProviderMapper;
import com.caijinxian.homeservice.mapper.ReviewMapper;
import com.caijinxian.homeservice.mapper.ServiceItemMapper;
import com.caijinxian.homeservice.mapper.ServiceOrderMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;

/**
 * 订单核心业务：创建预约、按用户查询、状态机流转与展示字段补全。
 */
@Service
public class OrderService {

    /** 正常服务流程 */
    public static final List<String> FLOW = Collections.unmodifiableList(
            Arrays.asList("CREATED", "CONFIRMED", "IN_SERVICE", "COMPLETED"));

    private static final Map<String, String> STATUS_TEXT = new LinkedHashMap<String, String>();
    private static final Map<String, List<String>> TRANSITIONS = new HashMap<String, List<String>>();

    static {
        STATUS_TEXT.put("CREATED", "待确认");
        STATUS_TEXT.put("CONFIRMED", "已确认");
        STATUS_TEXT.put("IN_SERVICE", "服务中");
        STATUS_TEXT.put("COMPLETED", "已完成");
        STATUS_TEXT.put("CANCELLED", "已取消");

        TRANSITIONS.put("CREATED", Arrays.asList("CONFIRMED", "CANCELLED"));
        TRANSITIONS.put("CONFIRMED", Arrays.asList("IN_SERVICE", "CANCELLED"));
        TRANSITIONS.put("IN_SERVICE", Collections.singletonList("COMPLETED"));
        TRANSITIONS.put("COMPLETED", Collections.<String>emptyList());
        TRANSITIONS.put("CANCELLED", Collections.<String>emptyList());
    }

    private static final DateTimeFormatter ORDER_NO_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final Random RANDOM = new Random();

    private final ServiceOrderMapper orderMapper;
    private final ServiceItemMapper serviceItemMapper;
    private final ProviderMapper providerMapper;
    private final ReviewMapper reviewMapper;

    public OrderService(ServiceOrderMapper orderMapper,
                        ServiceItemMapper serviceItemMapper,
                        ProviderMapper providerMapper,
                        ReviewMapper reviewMapper) {
        this.orderMapper = orderMapper;
        this.serviceItemMapper = serviceItemMapper;
        this.providerMapper = providerMapper;
        this.reviewMapper = reviewMapper;
    }

    /** 普通用户查看自己的订单记录，可按状态筛选。 */
    public List<ServiceOrder> listByUser(Long userId, String status) {
        QueryWrapper<ServiceOrder> wrapper = new QueryWrapper<ServiceOrder>();
        wrapper.eq("user_id", userId);
        if (StringUtils.hasText(status)) {
            wrapper.eq("status", status.trim());
        }
        wrapper.orderByDesc("created_at");
        List<ServiceOrder> orders = orderMapper.selectList(wrapper);
        enrich(orders);
        return orders;
    }

    /** 管理员查看全部订单，支持状态和关键字筛选。 */
    public List<ServiceOrder> listAll(String status, String keyword) {
        QueryWrapper<ServiceOrder> wrapper = new QueryWrapper<ServiceOrder>();
        if (StringUtils.hasText(status)) {
            wrapper.eq("status", status.trim());
        }
        if (StringUtils.hasText(keyword)) {
            String value = keyword.trim();
            wrapper.and(w -> w.like("order_no", value)
                    .or().like("address", value)
                    .or().like("contact_name", value)
                    .or().like("contact_phone", value));
        }
        wrapper.orderByDesc("created_at");
        List<ServiceOrder> orders = orderMapper.selectList(wrapper);
        enrich(orders);
        return orders;
    }

    public ServiceOrder detail(Long id, Long userId, boolean admin) {
        ServiceOrder order = orderMapper.selectById(id);
        if (order == null) {
            throw new BizException("订单不存在");
        }
        if (!admin && !Objects.equals(order.getUserId(), userId)) {
            throw new BizException("无权查看该订单");
        }
        enrich(Collections.singletonList(order));
        return order;
    }

    /**
     * 提交预约：校验服务项目、日期时间和联系方式，金额以服务项目价格为准。
     */
    @Transactional
    public ServiceOrder create(Long userId, ServiceOrder input) {
        if (input.getServiceId() == null) {
            throw new BizException("请选择服务项目");
        }
        ServiceItem service = serviceItemMapper.selectById(input.getServiceId());
        if (service == null || !Integer.valueOf(1).equals(service.getStatus())) {
            throw new BizException("该服务项目暂不可预约");
        }
        if (input.getServiceDate() == null) {
            throw new BizException("请选择服务日期");
        }
        if (input.getServiceDate().isBefore(LocalDate.now())) {
            throw new BizException("服务日期不能早于今天");
        }
        if (input.getStartTime() == null) {
            throw new BizException("请选择服务开始时间");
        }
        if (input.getEndTime() != null && !input.getEndTime().isAfter(input.getStartTime())) {
            throw new BizException("结束时间必须晚于开始时间");
        }

        String address = required(input.getAddress(), "请填写服务地址");
        if (address.length() > 255) {
            throw new BizException("服务地址不能超过 255 个字符");
        }
        String contactName = required(input.getContactName(), "请填写联系人");
        if (contactName.length() > 50) {
            throw new BizException("联系人不能超过 50 个字符");
        }
        String contactPhone = required(input.getContactPhone(), "请填写联系电话");
        if (!contactPhone.matches("^[0-9-]{6,20}$")) {
            throw new BizException("联系电话格式不正确");
        }
        String remark = trimToNull(input.getRemark());
        if (remark != null && remark.length() > 500) {
            throw new BizException("备注不能超过 500 个字符");
        }

        Provider provider = null;
        if (input.getProviderId() != null) {
            provider = providerMapper.selectById(input.getProviderId());
            if (provider == null) {
                throw new BizException("服务人员不存在");
            }
            if (!Integer.valueOf(1).equals(provider.getAvailable())) {
                throw new BizException("该服务人员当前不可预约，请重新选择");
            }
        }

        LocalDateTime now = LocalDateTime.now();
        ServiceOrder order = new ServiceOrder();
        order.setOrderNo("HS" + ORDER_NO_FORMAT.format(now) + String.format("%03d", RANDOM.nextInt(1000)));
        order.setUserId(userId);
        order.setServiceId(service.getId());
        order.setProviderId(provider == null ? null : provider.getId());
        order.setServiceDate(input.getServiceDate());
        order.setStartTime(input.getStartTime());
        order.setEndTime(input.getEndTime());
        order.setAddress(address);
        order.setContactName(contactName);
        order.setContactPhone(contactPhone);
        order.setRemark(remark);
        order.setAmount(service.getPrice());
        order.setStatus("CREATED");
        order.setCreatedAt(now);
        order.setUpdatedAt(now);
        orderMapper.insert(order);

        enrich(Collections.singletonList(order));
        return order;
    }

    /** 用户取消订单：只有待确认、已确认状态可以取消。 */
    public ServiceOrder cancel(Long id, Long userId) {
        ServiceOrder order = orderMapper.selectById(id);
        if (order == null) {
            throw new BizException("订单不存在");
        }
        if (!Objects.equals(order.getUserId(), userId)) {
            throw new BizException("无权操作该订单");
        }
        if (!"CREATED".equals(order.getStatus()) && !"CONFIRMED".equals(order.getStatus())) {
            throw new BizException("当前订单状态不支持取消");
        }
        return updateStatus(id, "CANCELLED", userId, false);
    }

    /**
     * 状态流转。普通用户只能取消自己的订单；管理员可以按状态机推进任何订单。
     */
    @Transactional
    public ServiceOrder updateStatus(Long id, String target, Long userId, boolean admin) {
        if (!StringUtils.hasText(target) || !STATUS_TEXT.containsKey(target)) {
            throw new BizException("非法订单状态");
        }
        ServiceOrder order = orderMapper.selectById(id);
        if (order == null) {
            throw new BizException("订单不存在");
        }
        if (!admin && !Objects.equals(order.getUserId(), userId)) {
            throw new BizException("无权操作该订单");
        }
        if (!admin && !"CANCELLED".equals(target)) {
            throw new BizException("普通用户只能取消订单");
        }
        if (Objects.equals(order.getStatus(), target)) {
            enrich(Collections.singletonList(order));
            return order;
        }

        List<String> allowed = TRANSITIONS.get(order.getStatus());
        if (allowed == null || !allowed.contains(target)) {
            throw new BizException("订单当前状态不允许变更为" + STATUS_TEXT.get(target));
        }

        order.setStatus(target);
        order.setUpdatedAt(LocalDateTime.now());
        orderMapper.updateById(order);

        if ("COMPLETED".equals(target)) {
            increaseCompletedCount(order.getProviderId());
        }
        enrich(Collections.singletonList(order));
        return order;
    }

    private void increaseCompletedCount(Long providerId) {
        if (providerId == null) {
            return;
        }
        Provider provider = providerMapper.selectById(providerId);
        if (provider == null) {
            return;
        }
        int completed = provider.getCompletedCount() == null ? 0 : provider.getCompletedCount();
        provider.setCompletedCount(completed + 1);
        providerMapper.updateById(provider);
    }

    /**
     * 补充服务项目名称、服务人员名称、状态中文名和是否已评价，
     * 让「我的订单」列表不依赖前端再发多次请求。
     */
    private void enrich(List<ServiceOrder> orders) {
        if (orders == null || orders.isEmpty()) {
            return;
        }
        Set<Long> serviceIds = new HashSet<Long>();
        Set<Long> providerIds = new HashSet<Long>();
        Set<Long> orderIds = new HashSet<Long>();
        for (ServiceOrder order : orders) {
            if (order.getServiceId() != null) {
                serviceIds.add(order.getServiceId());
            }
            if (order.getProviderId() != null) {
                providerIds.add(order.getProviderId());
            }
            if (order.getId() != null) {
                orderIds.add(order.getId());
            }
            order.setStatusText(statusText(order.getStatus()));
        }

        Map<Long, String> serviceNames = new HashMap<Long, String>();
        if (!serviceIds.isEmpty()) {
            for (ServiceItem item : serviceItemMapper.selectBatchIds(serviceIds)) {
                serviceNames.put(item.getId(), item.getName());
            }
        }
        Map<Long, String> providerNames = new HashMap<Long, String>();
        if (!providerIds.isEmpty()) {
            for (Provider provider : providerMapper.selectBatchIds(providerIds)) {
                providerNames.put(provider.getId(), provider.getName());
            }
        }
        Set<Long> reviewedOrderIds = new HashSet<Long>();
        if (!orderIds.isEmpty()) {
            List<Review> reviews = reviewMapper.selectList(
                    new QueryWrapper<Review>().in("order_id", orderIds));
            for (Review review : reviews) {
                reviewedOrderIds.add(review.getOrderId());
            }
        }
        for (ServiceOrder order : orders) {
            order.setServiceName(serviceNames.get(order.getServiceId()));
            order.setProviderName(providerNames.get(order.getProviderId()));
            order.setReviewed(reviewedOrderIds.contains(order.getId()));
        }
    }

    private String statusText(String status) {
        String text = STATUS_TEXT.get(status);
        return text == null ? status : text;
    }

    private String required(String value, String message) {
        if (!StringUtils.hasText(value)) {
            throw new BizException(message);
        }
        return value.trim();
    }

    private String trimToNull(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return value.trim();
    }
}
