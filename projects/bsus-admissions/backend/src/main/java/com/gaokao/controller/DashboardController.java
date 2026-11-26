package com.gaokao.controller;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.gaokao.common.R;
import com.gaokao.entity.AdmissionScore;
import com.gaokao.entity.Article;
import com.gaokao.entity.Major;
import com.gaokao.entity.ScoreRank;
import com.gaokao.entity.SysUser;
import com.gaokao.entity.University;
import com.gaokao.mapper.AdmissionScoreMapper;
import com.gaokao.mapper.ArticleMapper;
import com.gaokao.mapper.MajorMapper;
import com.gaokao.mapper.ScoreRankMapper;
import com.gaokao.mapper.SysUserMapper;
import com.gaokao.mapper.UniversityMapper;
import com.gaokao.security.UserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 首页概览数据（含图表数据）
 */
@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final UniversityMapper universityMapper;
    private final MajorMapper majorMapper;
    private final SysUserMapper userMapper;
    private final ArticleMapper articleMapper;
    private final AdmissionScoreMapper scoreMapper;
    private final ScoreRankMapper scoreRankMapper;

    @GetMapping("/summary")
    public R<Map<String, Object>> summary() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("universityCount", universityMapper.selectCount(Wrappers.<University>lambdaQuery()));
        result.put("majorCount", majorMapper.selectCount(Wrappers.<Major>lambdaQuery()));
        result.put("studentCount", userMapper.selectCount(
                Wrappers.<SysUser>lambdaQuery().eq(SysUser::getRole, "STUDENT")));
        result.put("teacherCount", userMapper.selectCount(
                Wrappers.<SysUser>lambdaQuery().eq(SysUser::getRole, "TEACHER")));
        result.put("articleCount", articleMapper.selectCount(Wrappers.<Article>lambdaQuery()));
        result.put("scoreRankCount", scoreRankMapper.selectCount(Wrappers.<ScoreRank>lambdaQuery()));
        result.put("scoreRecordCount", scoreMapper.selectCount(Wrappers.<AdmissionScore>lambdaQuery()));

        List<University> universities = universityMapper.selectList(
                Wrappers.<University>lambdaQuery().select(
                        University::getId, University::getName, University::getLevel,
                        University::getType, University::getProvince));
        Map<Long, University> universityMap = universities.stream()
                .collect(Collectors.toMap(University::getId, u -> u));

        result.put("levelDistribution", groupCount(universities, University::getLevel));
        result.put("typeDistribution", groupCount(universities, University::getType));

        List<AdmissionScore> scores = scoreMapper.selectList(Wrappers.<AdmissionScore>lambdaQuery());

        // 各年平均最低分趋势
        Map<Integer, List<AdmissionScore>> byYear = scores.stream()
                .filter(s -> s.getYear() != null && s.getMinScore() != null)
                .collect(Collectors.groupingBy(AdmissionScore::getYear, TreeMap::new, Collectors.toList()));
        List<Map<String, Object>> trend = new ArrayList<>();
        byYear.forEach((year, list) -> {
            Map<String, Object> point = new LinkedHashMap<>();
            point.put("year", year);
            point.put("avgMinScore", Math.round(list.stream()
                    .mapToInt(AdmissionScore::getMinScore).average().orElse(0) * 10) / 10.0);
            point.put("maxMinScore", list.stream().mapToInt(AdmissionScore::getMinScore).max().orElse(0));
            point.put("count", list.size());
            trend.add(point);
        });
        result.put("scoreTrend", trend);

        // 2025 年热门院校（取院校投档线 / 物理类，按最低分排序去重）
        java.util.Set<Long> seen = new java.util.HashSet<>();
        List<Map<String, Object>> hot = scores.stream()
                .filter(s -> s.getYear() != null && s.getYear() == 2025
                        && s.getMajorId() == null
                        && "物理类".equals(s.getSubjectGroup())
                        && s.getMinScore() != null
                        && seen.add(s.getUniversityId()))
                .sorted(Comparator.comparing(AdmissionScore::getMinScore).reversed())
                .limit(6)
                .map(s -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    University u = universityMap.get(s.getUniversityId());
                    item.put("universityId", s.getUniversityId());
                    item.put("name", u == null ? "未知院校" : u.getName());
                    item.put("province", u == null ? "" : u.getProvince());
                    item.put("level", u == null ? "" : u.getLevel());
                    item.put("minScore", s.getMinScore());
                    item.put("minRank", s.getMinRank());
                    item.put("planNum", s.getPlanNum());
                    return item;
                })
                .toList();
        result.put("hotUniversities", hot);

        List<Article> latest = articleMapper.selectList(Wrappers.<Article>lambdaQuery()
                .select(Article::getId, Article::getTitle, Article::getCategory, Article::getPublishTime)
                .orderByDesc(Article::getPublishTime)
                .last("limit 5"));
        result.put("latestArticles", latest);

        // 游客访问时 currentUser 为 null
        SysUser me = UserContext.get() == null ? null : userMapper.selectById(UserContext.get().getUserId());
        result.put("currentUser", me);
        return R.ok(result);
    }

    private List<Map<String, Object>> groupCount(List<University> list, Function<University, String> key) {
        Map<String, Long> counted = list.stream()
                .map(key)
                .filter(k -> k != null && !k.isBlank())
                .collect(Collectors.groupingBy(k -> k, TreeMap::new, Collectors.counting()));
        List<Map<String, Object>> data = new ArrayList<>();
        counted.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .forEach(e -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("name", e.getKey());
                    item.put("value", e.getValue());
                    data.add(item);
                });
        return data;
    }
}
