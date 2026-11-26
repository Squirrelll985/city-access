package com.gaokao.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.gaokao.common.BizException;
import com.gaokao.entity.AdmissionScore;
import com.gaokao.entity.RiskAssessment;
import com.gaokao.entity.University;
import com.gaokao.entity.VolunteerItem;
import com.gaokao.entity.VolunteerPlan;
import com.gaokao.mapper.AdmissionScoreMapper;
import com.gaokao.mapper.RiskAssessmentMapper;
import com.gaokao.mapper.UniversityMapper;
import com.gaokao.mapper.VolunteerItemMapper;
import com.gaokao.mapper.VolunteerPlanMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 志愿方案：保存 / 读取 / 条目排序 / 风险评估
 */
@Service
@RequiredArgsConstructor
public class VolunteerPlanService {

    private final VolunteerPlanMapper planMapper;
    private final VolunteerItemMapper itemMapper;
    private final RiskAssessmentMapper riskMapper;
    private final UniversityMapper collegeMapper;
    private final AdmissionScoreMapper scoreMapper;

    public List<VolunteerPlan> list(Long userId) {
        List<VolunteerPlan> plans = planMapper.selectList(Wrappers.<VolunteerPlan>lambdaQuery()
                .eq(VolunteerPlan::getUserId, userId)
                .orderByDesc(VolunteerPlan::getId));
        plans.forEach(p -> {
            Long c = itemMapper.selectCount(
                    Wrappers.<VolunteerItem>lambdaQuery().eq(VolunteerItem::getPlanId, p.getId()));
            p.setItemCount(c == null ? 0 : c.intValue());
        });
        return plans;
    }

    @Transactional(rollbackFor = Exception.class)
    public VolunteerPlan save(Long userId, VolunteerPlan plan) {
        plan.setUserId(userId);
        if (plan.getId() != null) {
            VolunteerPlan exists = get(plan.getId(), userId);
            plan.setCreatedAt(exists.getCreatedAt());
            planMapper.updateById(plan);
        } else {
            planMapper.insert(plan);
        }
        return plan;
    }

    @Transactional(rollbackFor = Exception.class)
    public void saveItems(Long userId, Long planId, List<VolunteerItem> items) {
        get(planId, userId);
        itemMapper.delete(Wrappers.<VolunteerItem>lambdaQuery().eq(VolunteerItem::getPlanId, planId));
        int i = 1;
        for (VolunteerItem item : items) {
            item.setId(null);
            item.setPlanId(planId);
            item.setSortNo(i++);
            if (item.getChecked() == null) {
                item.setChecked(1);
            }
            itemMapper.insert(item);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void reorder(Long userId, Long planId, List<Long> itemIds) {
        get(planId, userId);
        int i = 1;
        for (Long id : itemIds) {
            VolunteerItem item = itemMapper.selectById(id);
            if (item != null && planId.equals(item.getPlanId())) {
                item.setSortNo(i++);
                itemMapper.updateById(item);
            }
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long userId, Long planId) {
        get(planId, userId);
        itemMapper.delete(Wrappers.<VolunteerItem>lambdaQuery().eq(VolunteerItem::getPlanId, planId));
        riskMapper.delete(Wrappers.<RiskAssessment>lambdaQuery().eq(RiskAssessment::getPlanId, planId));
        planMapper.deleteById(planId);
    }

    public VolunteerPlan get(Long planId, Long userId) {
        VolunteerPlan plan = planMapper.selectById(planId);
        if (plan == null) {
            throw BizException.notFound("方案不存在");
        }
        if (!plan.getUserId().equals(userId)) {
            throw BizException.forbidden("只能查看自己的志愿方案");
        }
        return plan;
    }

    /** 方案详情：条目 + 展示字段 */
    public Map<String, Object> detail(Long userId, Long planId) {
        VolunteerPlan plan = get(planId, userId);
        List<VolunteerItem> items = itemMapper.selectList(Wrappers.<VolunteerItem>lambdaQuery()
                .eq(VolunteerItem::getPlanId, planId)
                .orderByAsc(VolunteerItem::getSortNo));
        enrich(items, plan.getProvince());
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("plan", plan);
        resp.put("items", items);
        resp.put("risk", assess(userId, planId));
        return resp;
    }

    /** 补全院校 / 专业 / 该省近三年分数线 */
    public void enrich(List<VolunteerItem> items, String province) {
        if (items.isEmpty()) {
            return;
        }
        List<Long> ids = items.stream().map(VolunteerItem::getCollegeId).distinct().toList();
        Map<Long, University> colleges = collegeMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(University::getId, u -> u, (a, b) -> a));
        var scoreQuery = Wrappers.<AdmissionScore>lambdaQuery()
                .in(AdmissionScore::getUniversityId, ids)
                .eq(AdmissionScore::getSubjectGroup, "物理类")
                .isNull(AdmissionScore::getMajorId)
                .orderByAsc(AdmissionScore::getYear);
        if (province != null && !province.isBlank()) {
            scoreQuery.eq(AdmissionScore::getProvince, province);
        }
        Map<Long, List<AdmissionScore>> history = scoreMapper.selectList(scoreQuery)
                .stream().collect(Collectors.groupingBy(AdmissionScore::getUniversityId));
        for (VolunteerItem item : items) {
            University u = colleges.get(item.getCollegeId());
            if (u != null) {
                item.setCollegeName(u.getName());
                item.setProvince(u.getProvince());
                item.setLevel(u.getLevel());
                item.setNature(u.getNature());
            }
            List<AdmissionScore> list = history.get(item.getCollegeId());
            if (list != null && !list.isEmpty()) {
                item.setScoreHistory(list.stream().map(s -> String.valueOf(s.getMinScore()))
                        .collect(Collectors.joining(" / ")));
                item.setRankHistory(list.stream().map(s -> String.valueOf(s.getMinRank()))
                        .collect(Collectors.joining(" / ")));
                AdmissionScore last = list.get(list.size() - 1);
                item.setLastMinScore(last.getMinScore());
                item.setLastMinRank(last.getMinRank());
            }
        }
    }

    /** 风险评估：冲稳保占比 + 提示 */
    @Transactional(rollbackFor = Exception.class)
    public RiskAssessment assess(Long userId, Long planId) {
        VolunteerPlan plan = get(planId, userId);
        List<VolunteerItem> items = itemMapper.selectList(Wrappers.<VolunteerItem>lambdaQuery()
                .eq(VolunteerItem::getPlanId, planId)
                .eq(VolunteerItem::getChecked, 1));
        int rush = (int) items.stream().filter(i -> "冲".equals(i.getLevelTag())).count();
        int stable = (int) items.stream().filter(i -> "稳".equals(i.getLevelTag())).count();
        int safe = (int) items.stream().filter(i -> "保".equals(i.getLevelTag())).count();
        int total = Math.max(1, items.size());
        List<String> tips = new ArrayList<>();
        double rushRatio = rush * 1.0 / total;

        if (items.isEmpty()) {
            tips.add("当前方案还没有勾选任何志愿。");
        } else {
            if (rushRatio > 0.45) {
                tips.add("冲刺志愿占比 " + Math.round(rushRatio * 100) + "%，比例偏高，建议适当增加稳妥和保底院校，降低滑档风险。");
            }
            if (safe == 0) {
                tips.add("没有保底志愿，一旦前面的志愿全部落空将直接滑档，建议至少保留 20% 的保底名额。");
            } else if (safe * 1.0 / total < 0.15) {
                tips.add("保底志愿偏少，建议增加到总志愿数的 20% 以上。");
            }
            if (stable == 0) {
                tips.add("缺少稳妥档志愿，梯度断层明显。");
            }
            if (items.size() < 20) {
                tips.add("志愿总数较少（" + items.size() + " 条），建议填满 96 条以提高录取机会。");
            }
            if (tips.isEmpty()) {
                tips.add("冲稳保比例合理，梯度较为平滑。");
            }
        }

        int collegeCount = (int) items.stream().map(VolunteerItem::getCollegeId).distinct().count();
        if (items.size() > 0 && collegeCount * 1.0 / items.size() < 0.4) {
            tips.add("同一所院校的专业志愿过于集中，建议分散到更多院校。");
        }

        String level;
        double riskScore = rushRatio * 1.2 + (safe == 0 ? 0.3 : 0);
        if (riskScore >= 0.75) {
            level = "高";
        } else if (riskScore >= 0.4) {
            level = "中";
        } else {
            level = "低";
        }

        RiskAssessment risk = new RiskAssessment();
        risk.setPlanId(planId);
        risk.setRushCount(rush);
        risk.setStableCount(stable);
        risk.setSafeCount(safe);
        risk.setRiskLevel(level);
        risk.setRiskText(String.join("\n", tips));

        RiskAssessment old = riskMapper.selectOne(Wrappers.<RiskAssessment>lambdaQuery()
                .eq(RiskAssessment::getPlanId, planId).last("limit 1"));
        if (old != null) {
            risk.setId(old.getId());
            risk.setCreatedAt(old.getCreatedAt());
            riskMapper.updateById(risk);
        } else {
            riskMapper.insert(risk);
        }
        return risk;
    }
}
