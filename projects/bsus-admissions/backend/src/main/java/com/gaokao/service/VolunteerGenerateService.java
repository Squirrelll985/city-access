package com.gaokao.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.gaokao.common.BizException;
import com.gaokao.dto.GenerateRequest;
import com.gaokao.entity.AdmissionScore;
import com.gaokao.entity.CollegeMajor;
import com.gaokao.entity.Major;
import com.gaokao.entity.University;
import com.gaokao.entity.UniversityDorm;
import com.gaokao.entity.VolunteerItem;
import com.gaokao.mapper.AdmissionScoreMapper;
import com.gaokao.mapper.CollegeMajorMapper;
import com.gaokao.mapper.MajorMapper;
import com.gaokao.mapper.UniversityDormMapper;
import com.gaokao.mapper.UniversityMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 志愿推荐算法：按位次把院校分成 冲 / 稳 / 保 三档，最多生成 96 条
 */
@Service
@RequiredArgsConstructor
public class VolunteerGenerateService {

    private static final int MAX_ITEMS = 96;

    private final AdmissionScoreMapper scoreMapper;
    private final UniversityMapper collegeMapper;
    private final CollegeMajorMapper collegeMajorMapper;
    private final MajorMapper majorMapper;
    private final UniversityDormMapper dormMapper;

    public Map<String, Object> generate(GenerateRequest req) {
        if (req.getRankNo() == null || req.getRankNo() <= 0) {
            throw BizException.of("请先填写位次（位次是分档的核心依据）");
        }
        String province = StringUtils.hasText(req.getProvince()) ? req.getProvince() : "浙江";
        String group = resolveGroup(req.getSubjects());
        int myRank = req.getRankNo();
        int limit = Math.min(req.getLimit() == null ? MAX_ITEMS : req.getLimit(), MAX_ITEMS);

        // 取该省 2025 年院校投档线
        List<AdmissionScore> scores = scoreMapper.selectList(Wrappers.<AdmissionScore>lambdaQuery()
                .eq(AdmissionScore::getProvince, province)
                .eq(AdmissionScore::getYear, 2025)
                .eq(AdmissionScore::getSubjectGroup, group)
                .isNull(AdmissionScore::getMajorId));
        if (scores.isEmpty()) {
            throw BizException.of(province + " 暂无投档数据，请换一个省份试试");
        }

        List<Long> collegeIds = scores.stream().map(AdmissionScore::getUniversityId).distinct().toList();
        Map<Long, University> collegeMap = collegeMapper.selectBatchIds(collegeIds).stream()
                .collect(Collectors.toMap(University::getId, u -> u, (a, b) -> a));

        // 专业：每校取 1 个（受专业偏好影响）
        Map<Long, List<CollegeMajor>> cmMap = collegeMajorMapper.selectList(
                        Wrappers.<CollegeMajor>lambdaQuery().in(CollegeMajor::getCollegeId, collegeIds))
                .stream().collect(Collectors.groupingBy(CollegeMajor::getCollegeId));
        Map<Long, Major> majorMap = majorMapper.selectList(null).stream()
                .collect(Collectors.toMap(Major::getId, m -> m, (a, b) -> a));

        // 宿舍简况
        Map<Long, String> dormMap = new HashMap<>();
        dormMapper.selectList(Wrappers.<UniversityDorm>lambdaQuery().in(UniversityDorm::getUniversityId, collegeIds))
                .forEach(d -> dormMap.merge(d.getUniversityId(),
                        d.getBedCount() + "人间" + (d.getHasAircon() != null && d.getHasAircon() == 1 ? "·空调" : "")
                                + (d.getHasPrivateBath() != null && d.getHasPrivateBath() == 1 ? "·独卫" : ""),
                        (a, b) -> a));

        List<String> levelPrefs = split(req.getLevelPref());
        List<String> majorPrefs = split(req.getMajorPref());
        List<String> cityPrefs = split(req.getCityPref());

        List<VolunteerItem> rush = new ArrayList<>();
        List<VolunteerItem> stable = new ArrayList<>();
        List<VolunteerItem> safe = new ArrayList<>();

        for (AdmissionScore s : scores) {
            University college = collegeMap.get(s.getUniversityId());
            if (college == null) {
                continue;
            }
            if (!levelPrefs.isEmpty() && !matchLevel(college, levelPrefs)) {
                continue;
            }
            if (!cityPrefs.isEmpty() && !cityPrefs.contains(college.getProvince())
                    && !cityPrefs.contains(college.getCity())) {
                continue;
            }
            Integer minRank = s.getMinRank();
            if (minRank == null || minRank <= 0) {
                continue;
            }
            Major major = pickMajor(cmMap.get(college.getId()), majorPrefs, majorMap);
            if (major == null) {
                continue;
            }
            double ratio = minRank * 1.0 / myRank;
            VolunteerItem item = new VolunteerItem();
            item.setCollegeId(college.getId());
            item.setMajorId(major.getId());
            item.setCollegeName(college.getName());
            item.setMajorName(major.getName());
            item.setProvince(college.getProvince());
            item.setLevel(college.getLevel());
            item.setNature(college.getNature());
            item.setLastMinScore(s.getMinScore());
            item.setLastMinRank(minRank);
            item.setDormBrief(dormMap.get(college.getId()));
            item.setProbability(probability(ratio));
            if (ratio < 0.90) {
                item.setLevelTag("冲");
                rush.add(item);
            } else if (ratio < 1.25) {
                item.setLevelTag("稳");
                stable.add(item);
            } else {
                item.setLevelTag("保");
                safe.add(item);
            }
        }

        // 冲：录取线高于自己的，位次差小的优先；稳：接近的优先；保：越稳越靠后
        rush.sort(Comparator.comparingDouble(i -> Math.abs(i.getLastMinRank() * 1.0 / myRank - 0.75)));
        stable.sort(Comparator.comparingDouble(i -> Math.abs(i.getLastMinRank() * 1.0 / myRank - 1.05)));
        safe.sort(Comparator.comparingInt(VolunteerItem::getLastMinRank));

        List<VolunteerItem> result = new ArrayList<>();
        // 冲 30% / 稳 40% / 保 30%
        int nRush = Math.max(1, (int) Math.round(limit * 0.3));
        int nStable = (int) Math.round(limit * 0.4);
        int nSafe = limit - nRush - nStable;
        List<VolunteerItem> chosenRush = pick(rush, nRush);
        List<VolunteerItem> chosenStable = pick(stable, nStable);
        List<VolunteerItem> chosenSafe = pick(safe, nSafe);
        // 某一档不够时，优先用稳妥、保底补，最后才补冲刺，避免冲的占比过高
        int gap = limit - chosenRush.size() - chosenStable.size() - chosenSafe.size();
        if (gap > 0) {
            List<VolunteerItem> pool = new ArrayList<>();
            pool.addAll(stable.subList(chosenStable.size(), stable.size()));
            pool.addAll(safe.subList(chosenSafe.size(), safe.size()));
            pool.addAll(rush.subList(chosenRush.size(), rush.size()));
            chosenStable.addAll(pick(pool, Math.min(gap, pool.size())));
        }
        result.addAll(chosenRush);
        result.addAll(chosenStable);
        result.addAll(chosenSafe);

        for (int i = 0; i < result.size(); i++) {
            result.get(i).setSortNo(i + 1);
            result.get(i).setChecked(1);
            fillHistory(result.get(i), province, group);
        }

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("items", result);
        resp.put("total", result.size());
        resp.put("rushCount", result.stream().filter(i -> "冲".equals(i.getLevelTag())).count());
        resp.put("stableCount", result.stream().filter(i -> "稳".equals(i.getLevelTag())).count());
        resp.put("safeCount", result.stream().filter(i -> "保".equals(i.getLevelTag())).count());
        resp.put("province", province);
        resp.put("subjectGroup", group);
        resp.put("myRank", myRank);
        resp.put("myScore", req.getScore());
        return resp;
    }

    /** 该省近三年分数 / 位次（用于列表展示） */
    private void fillHistory(VolunteerItem item, String province, String group) {
        List<AdmissionScore> history = scoreMapper.selectList(Wrappers.<AdmissionScore>lambdaQuery()
                .eq(AdmissionScore::getUniversityId, item.getCollegeId())
                .eq(AdmissionScore::getProvince, province)
                .eq(AdmissionScore::getSubjectGroup, group)
                .isNull(AdmissionScore::getMajorId)
                .orderByAsc(AdmissionScore::getYear));
        if (history.isEmpty()) {
            return;
        }
        item.setScoreHistory(history.stream().map(h -> String.valueOf(h.getMinScore()))
                .collect(Collectors.joining(" / ")));
        item.setRankHistory(history.stream().map(h -> String.valueOf(h.getMinRank()))
                .collect(Collectors.joining(" / ")));
        AdmissionScore last = history.get(history.size() - 1);
        item.setLastMinScore(last.getMinScore());
        item.setLastMinRank(last.getMinRank());
    }

    private List<VolunteerItem> pick(List<VolunteerItem> src, int n) {
        return src.subList(0, Math.min(n, src.size()));
    }

    private boolean matchLevel(University u, List<String> prefs) {
        for (String p : prefs) {
            switch (p) {
                case "985" -> { if (u.getIs985() != null && u.getIs985() == 1) return true; }
                case "211" -> { if (u.getIs211() != null && u.getIs211() == 1) return true; }
                case "双一流" -> { if (u.getIsDoubleFirst() != null && u.getIsDoubleFirst() == 1) return true; }
                case "公办" -> { if ("公办".equals(u.getNature())) return true; }
                case "民办" -> { if ("民办".equals(u.getNature())) return true; }
                case "本科" -> { if ("本科".equals(u.getLevel())) return true; }
                case "专科" -> { if ("专科".equals(u.getLevel())) return true; }
                default -> { }
            }
        }
        return false;
    }

    private Major pickMajor(List<CollegeMajor> list, List<String> majorPrefs, Map<Long, Major> majorMap) {
        if (list == null || list.isEmpty()) {
            return null;
        }
        if (!majorPrefs.isEmpty()) {
            for (CollegeMajor cm : list) {
                Major m = majorMap.get(cm.getMajorId());
                if (m != null && (majorPrefs.contains(m.getCategory())
                        || majorPrefs.contains(m.getMajorClass())
                        || majorPrefs.stream().anyMatch(p -> m.getName().contains(p)))) {
                    return m;
                }
            }
        }
        CollegeMajor first = list.get(0);
        return majorMap.get(first.getMajorId());
    }

    private int probability(double ratio) {
        if (ratio >= 1.0) {
            return (int) Math.min(97, 60 + (ratio - 1) * 90);
        }
        return (int) Math.max(5, 55 * Math.pow(ratio, 1.6));
    }

    private String resolveGroup(String subjects) {
        if (subjects == null) {
            return "物理类";
        }
        boolean hasPhysics = subjects.contains("物理");
        return hasPhysics ? "物理类" : "历史类";
    }

    private List<String> split(String s) {
        if (!StringUtils.hasText(s)) {
            return new ArrayList<>();
        }
        return Arrays.stream(s.split("[,，\\s]+")).filter(StringUtils::hasText).toList();
    }
}
