package com.blog.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.blog.dto.StatisticsDtos;
import com.blog.entity.Comment;
import com.blog.entity.User;
import com.blog.mapper.CommentMapper;
import com.blog.mapper.UserMapper;
import com.blog.mapper.VisitLogMapper;
import com.blog.util.CacheService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 统计业务：概览指标、访问趋势、热门文章。
 */
@Service
@RequiredArgsConstructor
public class StatisticsService {

    private final ArticleService articleService;

    private final CommentMapper commentMapper;

    private final UserMapper userMapper;

    private final VisitLogMapper visitLogMapper;

    private final CacheService cacheService;

    public StatisticsDtos.OverviewVO overview() {
        StatisticsDtos.OverviewVO vo = new StatisticsDtos.OverviewVO();
        vo.setArticleCount(articleService.countAll());
        vo.setPublishedCount(articleService.countPublished());

        Long commentCount = commentMapper.selectCount(Wrappers.<Comment>lambdaQuery());
        vo.setCommentCount(commentCount == null ? 0 : commentCount);
        Long pending = commentMapper.selectCount(Wrappers.<Comment>lambdaQuery().eq(Comment::getStatus, 0));
        vo.setPendingCommentCount(pending == null ? 0 : pending);

        Long userCount = userMapper.selectCount(Wrappers.<User>lambdaQuery());
        vo.setUserCount(userCount == null ? 0 : userCount);

        vo.setTotalViews(articleService.sumViews());

        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        vo.setTodayViews(visitLogMapper.countBetween(todayStart, todayStart.plusDays(1)));
        long hllUv = cacheService.pfCount("blog:uv:" + LocalDate.now());
        long dbUv = visitLogMapper.countDistinctIpBetween(todayStart, todayStart.plusDays(1));
        vo.setTodayUv(Math.max(hllUv, dbUv));
        return vo;
    }

    public List<StatisticsDtos.TrendPoint> trend(int days) {
        int range = Math.max(1, Math.min(days, 30));
        LocalDate start = LocalDate.now().minusDays(range - 1L);
        List<Map<String, Object>> rows = visitLogMapper.selectDailyTrend(start.atStartOfDay());

        Map<String, StatisticsDtos.TrendPoint> map = new HashMap<>();
        for (Map<String, Object> row : rows) {
            StatisticsDtos.TrendPoint point = new StatisticsDtos.TrendPoint();
            String day = Objects.toString(row.get("day"), "");
            point.setDate(day);
            point.setViews(row.get("views") == null ? 0 : ((Number) row.get("views")).longValue());
            point.setUv(row.get("uv") == null ? 0 : ((Number) row.get("uv")).longValue());
            map.put(day, point);
        }

        List<StatisticsDtos.TrendPoint> result = new ArrayList<>(range);
        for (int i = 0; i < range; i++) {
            String day = start.plusDays(i).toString();
            StatisticsDtos.TrendPoint point = map.get(day);
            if (point == null) {
                point = new StatisticsDtos.TrendPoint();
                point.setDate(day);
                point.setViews(0);
                point.setUv(0);
            }
            result.add(point);
        }
        return result;
    }

    public List<?> hot(int limit) {
        return articleService.hot(limit);
    }
}
