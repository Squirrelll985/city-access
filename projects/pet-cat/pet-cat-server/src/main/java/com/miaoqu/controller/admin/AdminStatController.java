package com.miaoqu.controller.admin;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.miaoqu.common.Result;
import com.miaoqu.entity.CatAdoption;
import com.miaoqu.entity.CatInfo;
import com.miaoqu.entity.CommunityPost;
import com.miaoqu.entity.Orders;
import com.miaoqu.entity.ServiceAppointment;
import com.miaoqu.entity.SysUser;
import com.miaoqu.mapper.StatMapper;
import com.miaoqu.service.CatAdoptionService;
import com.miaoqu.service.CatInfoService;
import com.miaoqu.service.CommunityPostService;
import com.miaoqu.service.OrdersService;
import com.miaoqu.service.ServiceAppointmentService;
import com.miaoqu.service.SysUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 后台数据看板接口
 */
@RestController
@RequestMapping("/api/admin/stat")
public class AdminStatController {

    @Autowired
    private SysUserService userService;
    @Autowired
    private CatInfoService catInfoService;
    @Autowired
    private OrdersService ordersService;
    @Autowired
    private CatAdoptionService adoptionService;
    @Autowired
    private ServiceAppointmentService appointmentService;
    @Autowired
    private CommunityPostService postService;
    @Autowired
    private StatMapper statMapper;

    /**
     * 看板汇总数据
     */
    @GetMapping("/overview")
    public Result<Map<String, Object>> overview() {
        Map<String, Object> data = new HashMap<>(24);
        data.put("userCount", userService.count());
        data.put("catCount", catInfoService.count(Wrappers.<CatInfo>lambdaQuery().ne(CatInfo::getStatus, 3)));
        data.put("adoptedCount", catInfoService.count(Wrappers.<CatInfo>lambdaQuery().eq(CatInfo::getStatus, 2)));
        data.put("orderCount", ordersService.count());
        data.put("postCount", postService.count(Wrappers.<CommunityPost>lambdaQuery().eq(CommunityPost::getStatus, 1)));
        data.put("adoptionPending", adoptionService.count(Wrappers.<CatAdoption>lambdaQuery()
                .eq(CatAdoption::getStatus, 0)));
        data.put("appointmentPending", appointmentService.count(Wrappers.<ServiceAppointment>lambdaQuery()
                .eq(ServiceAppointment::getStatus, 0)));
        data.put("shipPending", ordersService.count(Wrappers.<Orders>lambdaQuery().eq(Orders::getStatus, 1)));

        List<Orders> paid = ordersService.list(Wrappers.<Orders>lambdaQuery()
                .in(Orders::getStatus, 1, 2, 3));
        BigDecimal amount = BigDecimal.ZERO;
        for (Orders o : paid) {
            amount = amount.add(o.getPayAmount() == null ? BigDecimal.ZERO : o.getPayAmount());
        }
        data.put("totalAmount", amount);

        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        List<Orders> todayOrders = ordersService.list(Wrappers.<Orders>lambdaQuery()
                .ge(Orders::getCreateTime, todayStart));
        BigDecimal todayAmount = BigDecimal.ZERO;
        for (Orders o : todayOrders) {
            if (o.getStatus() != null && o.getStatus() != 0 && o.getStatus() != 4) {
                todayAmount = todayAmount.add(o.getPayAmount() == null ? BigDecimal.ZERO : o.getPayAmount());
            }
        }
        data.put("todayOrder", todayOrders.size());
        data.put("todayAmount", todayAmount);

        // 近七日订单趋势
        LocalDateTime start = LocalDate.now().minusDays(6).atStartOfDay();
        List<Map<String, Object>> trend = statMapper.orderTrend(start);
        data.put("orderTrend", fillDays(trend, start));

        List<Map<String, Object>> userTrend = statMapper.userTrend(start);
        data.put("userTrend", fillDays(userTrend, start));

        data.put("categorySales", statMapper.categorySales());
        data.put("topProducts", statMapper.topProducts());

        String[] statusNames = {"待领养", "审核中", "已领养", "已下架"};
        List<Map<String, Object>> catStatus = new ArrayList<>();
        for (Map<String, Object> row : statMapper.catStatus()) {
            int idx = Integer.parseInt(String.valueOf(row.get("name")));
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", idx >= 0 && idx < statusNames.length ? statusNames[idx] : "其它");
            item.put("value", row.get("value"));
            catStatus.add(item);
        }
        data.put("catStatus", catStatus);
        return Result.success(data);
    }

    private List<Map<String, Object>> fillDays(List<Map<String, Object>> rows, LocalDateTime start) {
        Map<String, Map<String, Object>> index = new HashMap<>();
        for (Map<String, Object> row : rows) {
            index.put(String.valueOf(row.get("d")), row);
        }
        List<Map<String, Object>> list = new ArrayList<>();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MM-dd");
        for (int i = 0; i < 7; i++) {
            LocalDate day = start.toLocalDate().plusDays(i);
            String key = day.toString();
            Map<String, Object> row = index.get(key);
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("date", day.format(fmt));
            item.put("count", row == null ? 0 : row.get("c"));
            item.put("amount", row == null ? 0 : row.get("a"));
            list.add(item);
        }
        return list;
    }
}
