package com.lab.service.impl;

import com.lab.mapper.ConsumableMapper;
import com.lab.mapper.DeviceMapper;
import com.lab.mapper.ReservationMapper;
import com.lab.mapper.SysUserMapper;
import com.lab.security.UserContext;
import com.lab.service.StatsService;
import com.lab.vo.DeviceUsageVO;
import com.lab.vo.NameValueVO;
import com.lab.vo.OverviewVO;
import com.lab.vo.TrendVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 数据统计实现
 */
@Service
@RequiredArgsConstructor
public class StatsServiceImpl implements StatsService {

    private static final DateTimeFormatter DAY_FORMAT = DateTimeFormatter.ofPattern("MM-dd");

    /** 状态中文名，按前端展示顺序排列 */
    private static final Map<String, String> STATUS_NAMES = new LinkedHashMap<>();

    static {
        STATUS_NAMES.put("PENDING", "待审批");
        STATUS_NAMES.put("APPROVED", "已通过");
        STATUS_NAMES.put("REJECTED", "已驳回");
        STATUS_NAMES.put("CANCELLED", "已取消");
        STATUS_NAMES.put("USING", "使用中");
        STATUS_NAMES.put("RETURNED", "已归还");
        STATUS_NAMES.put("OVERDUE", "已逾期");
    }

    private final DeviceMapper deviceMapper;
    private final SysUserMapper userMapper;
    private final ReservationMapper reservationMapper;
    private final ConsumableMapper consumableMapper;

    @Override
    public OverviewVO overview() {
        Long userId = UserContext.getUserId();
        OverviewVO vo = new OverviewVO();
        Long deviceCount = deviceMapper.selectCount(null);
        Long userCount = userMapper.selectCount(null);
        vo.setDeviceCount(deviceCount == null ? 0L : deviceCount);
        vo.setUserCount(userCount == null ? 0L : userCount);
        vo.setTodayCount(reservationMapper.countToday());
        vo.setPendingCount(reservationMapper.countByStatus("PENDING"));
        vo.setLowStockCount(consumableMapper.countLowStock());
        // 学生的 myXxx 才有意义；管理员没有预约，自然为 0
        if (userId != null) {
            vo.setMyPending(reservationMapper.countByUserAndStatus(userId, "PENDING"));
            vo.setMyUsing(reservationMapper.countByUserAndStatus(userId, "USING"));
            vo.setMyFinished(reservationMapper.countByUserAndStatus(userId, "RETURNED"));
            vo.setMyTotal(reservationMapper.countByUser(userId));
        } else {
            vo.setMyPending(0L);
            vo.setMyUsing(0L);
            vo.setMyFinished(0L);
            vo.setMyTotal(0L);
        }
        return vo;
    }

    @Override
    public List<TrendVO> trend(int days) {
        int dayCount = Math.min(Math.max(days, 1), 90);
        LocalDate today = LocalDate.now();
        LocalDate startDay = today.minusDays(dayCount - 1L);

        // 查询结果按 MM-dd 分组，再补全没有数据的日期
        Map<String, Long> countMap = new HashMap<>();
        for (Map<String, Object> row : reservationMapper.selectTrend(startDay.atStartOfDay())) {
            Object key = row.get("d");
            Object value = row.get("c");
            if (key != null && value instanceof Number number) {
                countMap.put(key.toString(), number.longValue());
            }
        }

        List<TrendVO> list = new ArrayList<>();
        for (int i = 0; i < dayCount; i++) {
            LocalDate day = startDay.plusDays(i);
            String label = day.format(DAY_FORMAT);
            list.add(new TrendVO(label, countMap.getOrDefault(label, 0L)));
        }
        return list;
    }

    @Override
    public List<DeviceUsageVO> deviceUsage(int limit) {
        int size = Math.min(Math.max(limit, 1), 20);
        List<DeviceUsageVO> list = new ArrayList<>();
        for (Map<String, Object> row : reservationMapper.selectDeviceUsage(size)) {
            String name = row.get("name") == null ? "" : row.get("name").toString();
            long count = row.get("cnt") instanceof Number number ? number.longValue() : 0L;
            list.add(new DeviceUsageVO(name, count));
        }
        return list;
    }

    @Override
    public List<NameValueVO> statusDistribution() {
        Map<String, Long> countMap = new HashMap<>();
        for (Map<String, Object> row : reservationMapper.selectStatusCount()) {
            String status = row.get("s") == null ? "" : row.get("s").toString();
            long count = row.get("c") instanceof Number number ? number.longValue() : 0L;
            countMap.put(status, count);
        }
        // 按固定顺序输出全部状态，没有数据的补 0，方便前端画图
        List<NameValueVO> list = new ArrayList<>();
        STATUS_NAMES.forEach((status, name) ->
                list.add(new NameValueVO(name, countMap.getOrDefault(status, 0L))));
        return list;
    }

    @Override
    public List<NameValueVO> categoryDistribution() {
        List<NameValueVO> list = new ArrayList<>();
        for (Map<String, Object> row : deviceMapper.selectCategoryCount()) {
            String name = row.get("name") == null ? "" : row.get("name").toString();
            long count = row.get("cnt") instanceof Number number ? number.longValue() : 0L;
            list.add(new NameValueVO(name, count));
        }
        return list;
    }
}
