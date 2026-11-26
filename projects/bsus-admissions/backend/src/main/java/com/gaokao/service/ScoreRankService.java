package com.gaokao.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.gaokao.common.BizException;
import com.gaokao.entity.ScoreRank;
import com.gaokao.mapper.ScoreRankMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 一分一段表业务
 */
@Service
@RequiredArgsConstructor
public class ScoreRankService {

    private final ScoreRankMapper scoreRankMapper;

    public IPage<ScoreRank> page(long current, long size, String province, Integer year,
                                 String subjectGroup, Integer minScore, Integer maxScore) {
        var wrapper = Wrappers.<ScoreRank>lambdaQuery();
        if (StringUtils.hasText(province)) {
            wrapper.eq(ScoreRank::getProvince, province);
        }
        if (year != null) {
            wrapper.eq(ScoreRank::getYear, year);
        }
        if (StringUtils.hasText(subjectGroup)) {
            wrapper.eq(ScoreRank::getSubjectGroup, subjectGroup);
        }
        if (minScore != null) {
            wrapper.ge(ScoreRank::getScore, minScore);
        }
        if (maxScore != null) {
            wrapper.le(ScoreRank::getScore, maxScore);
        }
        wrapper.orderByDesc(ScoreRank::getScore);
        return scoreRankMapper.selectPage(new Page<>(current, size), wrapper);
    }

    /**
     * 分数 → 位次换算：取不大于该分数、最接近的一条记录
     */
    public Map<String, Object> lookup(String province, Integer year, String subjectGroup, Integer score) {
        if (score == null) {
            throw BizException.of("请输入分数");
        }
        ScoreRank row = scoreRankMapper.selectOne(Wrappers.<ScoreRank>lambdaQuery()
                .eq(ScoreRank::getProvince, province)
                .eq(ScoreRank::getYear, year)
                .eq(ScoreRank::getSubjectGroup, subjectGroup)
                .le(ScoreRank::getScore, score)
                .orderByDesc(ScoreRank::getScore)
                .last("limit 1"));
        if (row == null) {
            throw BizException.of("没有查询到该条件下的位次数据，请检查省份 / 年份 / 科类");
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("score", score);
        result.put("queryScore", row.getScore());
        result.put("cumulative", row.getCumulative());
        result.put("personCount", row.getPersonCount());
        result.put("year", row.getYear());
        result.put("province", row.getProvince());
        result.put("subjectGroup", row.getSubjectGroup());
        result.put("sameScoreCount", sameCount(province, year, subjectGroup, row.getScore()));
        return result;
    }

    private int sameCount(String province, Integer year, String subjectGroup, Integer score) {
        ScoreRank row = scoreRankMapper.selectOne(Wrappers.<ScoreRank>lambdaQuery()
                .eq(ScoreRank::getProvince, province)
                .eq(ScoreRank::getYear, year)
                .eq(ScoreRank::getSubjectGroup, subjectGroup)
                .eq(ScoreRank::getScore, score)
                .last("limit 1"));
        return row == null || row.getPersonCount() == null ? 0 : row.getPersonCount();
    }

    /** 折线图数据：某条件下的分数-累计人数曲线 */
    public List<Map<String, Object>> chart(String province, Integer year, String subjectGroup,
                                           Integer minScore, Integer maxScore) {
        var wrapper = Wrappers.<ScoreRank>lambdaQuery()
                .eq(ScoreRank::getProvince, province)
                .eq(ScoreRank::getYear, year)
                .orderByAsc(ScoreRank::getScore);
        if (StringUtils.hasText(subjectGroup)) {
            wrapper.eq(ScoreRank::getSubjectGroup, subjectGroup);
        }
        if (minScore != null) {
            wrapper.ge(ScoreRank::getScore, minScore);
        }
        if (maxScore != null) {
            wrapper.le(ScoreRank::getScore, maxScore);
        }
        List<ScoreRank> list = scoreRankMapper.selectList(wrapper);
        List<Map<String, Object>> points = new ArrayList<>();
        for (ScoreRank r : list) {
            Map<String, Object> p = new LinkedHashMap<>();
            p.put("score", r.getScore());
            p.put("cumulative", r.getCumulative());
            p.put("personCount", r.getPersonCount());
            points.add(p);
        }
        return points;
    }

    /** 可选条件 */
    public Map<String, Object> options() {
        List<ScoreRank> all = scoreRankMapper.selectList(Wrappers.<ScoreRank>lambdaQuery()
                .select(ScoreRank::getProvince, ScoreRank::getYear, ScoreRank::getSubjectGroup));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("provinces", all.stream().map(ScoreRank::getProvince).filter(StringUtils::hasText)
                .distinct().sorted().toList());
        result.put("years", all.stream().map(ScoreRank::getYear).filter(y -> y != null)
                .distinct().sorted((a, b) -> b - a).toList());
        result.put("subjectGroups", all.stream().map(ScoreRank::getSubjectGroup).filter(StringUtils::hasText)
                .distinct().sorted().toList());
        return result;
    }

    public ScoreRank getById(Long id) {
        ScoreRank row = scoreRankMapper.selectById(id);
        if (row == null) {
            throw BizException.notFound("记录不存在");
        }
        return row;
    }

    public ScoreRank create(ScoreRank row) {
        validate(row);
        row.setId(null);
        scoreRankMapper.insert(row);
        return row;
    }

    public ScoreRank update(Long id, ScoreRank body) {
        getById(id);
        validate(body);
        body.setId(id);
        scoreRankMapper.updateById(body);
        return scoreRankMapper.selectById(id);
    }

    public void delete(Long id) {
        getById(id);
        scoreRankMapper.deleteById(id);
    }

    private void validate(ScoreRank row) {
        if (row.getYear() == null || !StringUtils.hasText(row.getProvince())
                || row.getScore() == null || row.getCumulative() == null) {
            throw BizException.of("年份、省份、分数、累计人数都不能为空");
        }
    }

    public long count() {
        Long c = scoreRankMapper.selectCount(Wrappers.<ScoreRank>lambdaQuery());
        return c == null ? 0 : c;
    }
}
