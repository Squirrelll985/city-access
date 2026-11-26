package com.gaokao.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.gaokao.common.BizException;
import com.gaokao.entity.AdmissionScore;
import com.gaokao.entity.Major;
import com.gaokao.entity.University;
import com.gaokao.mapper.AdmissionScoreMapper;
import com.gaokao.mapper.MajorMapper;
import com.gaokao.mapper.UniversityMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 历年分数线业务
 */
@Service
@RequiredArgsConstructor
public class AdmissionScoreService {

    private final AdmissionScoreMapper scoreMapper;
    private final UniversityMapper universityMapper;
    private final MajorMapper majorMapper;

    public IPage<AdmissionScore> page(long current, long size, Long universityId, Long majorId,
                                      Integer year, String province, String subjectGroup) {
        var wrapper = Wrappers.<AdmissionScore>lambdaQuery();
        if (universityId != null) {
            wrapper.eq(AdmissionScore::getUniversityId, universityId);
        }
        if (majorId != null) {
            wrapper.eq(AdmissionScore::getMajorId, majorId);
        }
        if (year != null) {
            wrapper.eq(AdmissionScore::getYear, year);
        }
        if (StringUtils.hasText(province)) {
            wrapper.eq(AdmissionScore::getProvince, province);
        }
        if (StringUtils.hasText(subjectGroup)) {
            wrapper.eq(AdmissionScore::getSubjectGroup, subjectGroup);
        }
        wrapper.orderByDesc(AdmissionScore::getYear).orderByAsc(AdmissionScore::getId);
        IPage<AdmissionScore> page = scoreMapper.selectPage(new Page<>(current, size), wrapper);
        fillNames(page.getRecords());
        return page;
    }

    public void fillNames(List<AdmissionScore> list) {
        if (list == null || list.isEmpty()) {
            return;
        }
        List<Long> uIds = list.stream().map(AdmissionScore::getUniversityId).filter(Objects::nonNull).distinct().toList();
        List<Long> mIds = list.stream().map(AdmissionScore::getMajorId).filter(Objects::nonNull).distinct().toList();
        Map<Long, String> uNames = uIds.isEmpty() ? Map.of()
                : universityMapper.selectBatchIds(uIds).stream()
                .collect(Collectors.toMap(University::getId, University::getName, (a, b) -> a));
        Map<Long, String> mNames = mIds.isEmpty() ? Map.of()
                : majorMapper.selectBatchIds(mIds).stream()
                .collect(Collectors.toMap(Major::getId, Major::getName, (a, b) -> a));
        list.forEach(s -> {
            s.setUniversityName(uNames.get(s.getUniversityId()));
            if (s.getMajorId() != null) {
                s.setMajorName(mNames.get(s.getMajorId()));
            }
        });
    }

    public AdmissionScore getById(Long id) {
        AdmissionScore score = scoreMapper.selectById(id);
        if (score == null) {
            throw BizException.notFound("分数线记录不存在");
        }
        return score;
    }

    public AdmissionScore create(AdmissionScore score) {
        checkRefs(score);
        score.setId(null);
        scoreMapper.insert(score);
        return score;
    }

    public AdmissionScore update(Long id, AdmissionScore body) {
        getById(id);
        checkRefs(body);
        body.setId(id);
        scoreMapper.updateById(body);
        return scoreMapper.selectById(id);
    }

    public void delete(Long id) {
        getById(id);
        scoreMapper.deleteById(id);
    }

    /** 某院校某专业历年分数趋势 */
    public List<AdmissionScore> trend(Long universityId, Long majorId, String province) {
        var wrapper = Wrappers.<AdmissionScore>lambdaQuery()
                .eq(AdmissionScore::getUniversityId, universityId);
        if (majorId != null) {
            wrapper.eq(AdmissionScore::getMajorId, majorId);
        }
        if (StringUtils.hasText(province)) {
            wrapper.eq(AdmissionScore::getProvince, province);
        }
        wrapper.orderByAsc(AdmissionScore::getYear);
        List<AdmissionScore> list = scoreMapper.selectList(wrapper);
        fillNames(list);
        return list;
    }

    /** 图表用：按年份聚合的平均最低分 */
    public List<Map<String, Object>> yearlySummary(Long universityId) {
        var wrapper = Wrappers.<AdmissionScore>lambdaQuery();
        if (universityId != null) {
            wrapper.eq(AdmissionScore::getUniversityId, universityId);
        }
        wrapper.orderByAsc(AdmissionScore::getYear);
        List<AdmissionScore> list = scoreMapper.selectList(wrapper);
        return list.stream()
                .filter(s -> s.getYear() != null)
                .collect(java.util.stream.Collectors.groupingBy(
                        AdmissionScore::getYear, java.util.TreeMap::new, java.util.stream.Collectors.toList()))
                .entrySet().stream()
                .map(e -> {
                    Map<String, Object> m = new java.util.LinkedHashMap<>();
                    m.put("year", e.getKey());
                    m.put("minScore", e.getValue().stream()
                            .filter(s -> s.getMinScore() != null)
                            .mapToInt(AdmissionScore::getMinScore).min().orElse(0));
                    m.put("avgScore", Math.round(e.getValue().stream()
                            .filter(s -> s.getMinScore() != null)
                            .mapToInt(AdmissionScore::getMinScore).average().orElse(0) * 10) / 10.0);
                    m.put("minRank", e.getValue().stream()
                            .filter(s -> s.getMinRank() != null)
                            .mapToInt(AdmissionScore::getMinRank).min().orElse(0));
                    m.put("planNum", e.getValue().stream()
                            .filter(s -> s.getPlanNum() != null)
                            .mapToInt(AdmissionScore::getPlanNum).sum());
                    return m;
                })
                .toList();
    }

    /** 可选年份 */
    public List<Integer> years() {
        return scoreMapper.selectList(Wrappers.<AdmissionScore>lambdaQuery()
                        .select(AdmissionScore::getYear))
                .stream()
                .map(AdmissionScore::getYear)
                .filter(y -> y != null)
                .distinct()
                .sorted((a, b) -> b - a)
                .toList();
    }

    private void checkRefs(AdmissionScore score) {
        if (score.getUniversityId() == null || universityMapper.selectById(score.getUniversityId()) == null) {
            throw BizException.of("院校不存在，请重新选择");
        }
        if (score.getMajorId() != null && majorMapper.selectById(score.getMajorId()) == null) {
            throw BizException.of("专业不存在，请重新选择");
        }
        if (score.getYear() == null) {
            throw BizException.of("年份不能为空");
        }
        if (!StringUtils.hasText(score.getProvince())) {
            throw BizException.of("省份不能为空");
        }
    }
}
