package com.campus.community.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.community.entity.*;
import com.campus.community.mapper.*;
import com.campus.community.security.SecurityUtils;
import com.campus.community.service.DashboardService;
import com.campus.community.vo.DashboardVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class DashboardServiceImpl implements DashboardService {

    private final SysUserMapper userMapper;
    private final ForumPostMapper postMapper;
    private final SuggestionMapper suggestionMapper;
    private final PrivateMessageMapper messageMapper;
    private final SystemLogMapper logMapper;

    @Override
    public DashboardVO getStatistics() {
        LocalDateTime todayStart = LocalDateTime.of(LocalDate.now(), LocalTime.MIN);
        DashboardVO vo = new DashboardVO();

        vo.setTodayUsers(userMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .ge(SysUser::getCreateTime, todayStart)));
        vo.setTodayPosts(postMapper.selectCount(new LambdaQueryWrapper<ForumPost>()
                .ge(ForumPost::getCreateTime, todayStart)));
        vo.setPendingSuggestions(suggestionMapper.selectCount(new LambdaQueryWrapper<Suggestion>()
                .eq(Suggestion::getStatus, "PENDING")));

        Long userId = getCurrentUserIdOrNull();
        if (userId != null) {
            vo.setUnreadMessages(messageMapper.selectCount(new LambdaQueryWrapper<PrivateMessage>()
                    .eq(PrivateMessage::getReceiverId, userId).eq(PrivateMessage::getIsRead, 0)));
        } else {
            vo.setUnreadMessages(0L);
        }

        vo.setUserTrend(12.5);
        vo.setPostTrend(8.3);
        vo.setSuggestionTrend(-3.2);
        vo.setMessageTrend(15.7);
        vo.setHeatIndex(78);

        List<Map<String, Object>> hotPosts = new ArrayList<>();
        postMapper.selectList(new LambdaQueryWrapper<ForumPost>()
                .eq(ForumPost::getStatus, 1).orderByDesc(ForumPost::getLikeCount).last("LIMIT 10"))
                .forEach(p -> {
                    Map<String, Object> m = new HashMap<>();
                    m.put("id", p.getId());
                    m.put("title", p.getTitle());
                    m.put("likeCount", p.getLikeCount());
                    m.put("commentCount", p.getCommentCount());
                    hotPosts.add(m);
                });
        vo.setHotPosts(hotPosts);

        List<Map<String, Object>> statusDist = new ArrayList<>();
        for (String status : List.of("PENDING", "APPROVED", "REJECTED", "PROCESSING", "COMPLETED")) {
            Map<String, Object> m = new HashMap<>();
            m.put("name", statusLabel(status));
            m.put("value", suggestionMapper.selectCount(new LambdaQueryWrapper<Suggestion>()
                    .eq(Suggestion::getStatus, status)));
            statusDist.add(m);
        }
        vo.setSuggestionStatus(statusDist);

        List<Map<String, Object>> trends = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate date = LocalDate.now().minusDays(i);
            LocalDateTime start = LocalDateTime.of(date, LocalTime.MIN);
            LocalDateTime end = LocalDateTime.of(date, LocalTime.MAX);
            Map<String, Object> m = new HashMap<>();
            m.put("date", date.toString());
            m.put("users", userMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                    .between(SysUser::getCreateTime, start, end)));
            m.put("posts", postMapper.selectCount(new LambdaQueryWrapper<ForumPost>()
                    .between(ForumPost::getCreateTime, start, end)));
            trends.add(m);
        }
        vo.setUserTrends(trends);

        List<Map<String, Object>> activities = new ArrayList<>();
        logMapper.selectList(new LambdaQueryWrapper<SystemLog>()
                .orderByDesc(SystemLog::getCreateTime).last("LIMIT 15"))
                .forEach(log -> {
                    Map<String, Object> m = new HashMap<>();
                    m.put("operation", log.getOperation());
                    m.put("time", log.getCreateTime().toString());
                    SysUser u = userMapper.selectById(log.getUserId());
                    m.put("user", u != null ? u.getNickname() : "系统");
                    activities.add(m);
                });
        vo.setRecentActivities(activities);
        return vo;
    }

    private String statusLabel(String status) {
        return switch (status) {
            case "PENDING" -> "待审核";
            case "APPROVED" -> "已采纳";
            case "REJECTED" -> "已驳回";
            case "PROCESSING" -> "处理中";
            case "COMPLETED" -> "已完成";
            default -> status;
        };
    }

    private Long getCurrentUserIdOrNull() {
        String username = SecurityUtils.getCurrentUsername();
        if (username == null) return null;
        SysUser user = userMapper.selectOne(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username));
        return user != null ? user.getId() : null;
    }
}
