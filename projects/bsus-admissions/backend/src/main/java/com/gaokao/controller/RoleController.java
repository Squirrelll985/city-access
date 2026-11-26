package com.gaokao.controller;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.gaokao.common.BizException;
import com.gaokao.common.R;
import com.gaokao.entity.AssessmentResult;
import com.gaokao.entity.SysUser;
import com.gaokao.entity.VolunteerItem;
import com.gaokao.entity.VolunteerPlan;
import com.gaokao.mapper.AssessmentResultMapper;
import com.gaokao.mapper.SysUserMapper;
import com.gaokao.mapper.VolunteerItemMapper;
import com.gaokao.mapper.VolunteerPlanMapper;
import com.gaokao.security.UserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 角色专属页面数据：考生 / 家长 / 教师
 */
@RestController
@RequestMapping("/api/role")
@RequiredArgsConstructor
public class RoleController {

    private final SysUserMapper userMapper;
    private final VolunteerPlanMapper planMapper;
    private final VolunteerItemMapper itemMapper;
    private final AssessmentResultMapper assessmentMapper;

    /** 考生页：我的成绩位次 + 方案概况 + 测评结论 */
    @GetMapping("/student/summary")
    public R<Map<String, Object>> studentSummary() {
        Long uid = UserContext.userId();
        SysUser me = userMapper.selectById(uid);
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("user", me);

        List<VolunteerPlan> plans = planMapper.selectList(Wrappers.<VolunteerPlan>lambdaQuery()
                .eq(VolunteerPlan::getUserId, uid)
                .orderByDesc(VolunteerPlan::getId));
        plans.forEach(p -> {
            Long c = itemMapper.selectCount(
                    Wrappers.<VolunteerItem>lambdaQuery().eq(VolunteerItem::getPlanId, p.getId()));
            p.setItemCount(c == null ? 0 : c.intValue());
        });
        resp.put("plans", plans);
        resp.put("planCount", plans.size());
        resp.put("latestPlan", plans.isEmpty() ? null : plans.get(0));

        AssessmentResult latest = assessmentMapper.selectOne(Wrappers.<AssessmentResult>lambdaQuery()
                .eq(AssessmentResult::getUserId, uid)
                .orderByDesc(AssessmentResult::getId)
                .last("limit 1"));
        resp.put("assessment", latest);
        return R.ok(resp);
    }

    /** 家长页：绑定的考生信息 + 其志愿方案（只读） */
    @GetMapping("/parent/child")
    public R<Map<String, Object>> parentChild() {
        SysUser parent = userMapper.selectById(UserContext.userId());
        Map<String, Object> resp = new LinkedHashMap<>();
        if (parent == null || parent.getBindUserId() == null) {
            resp.put("bound", false);
            resp.put("message", "还没有绑定考生账号，请联系考生在个人中心绑定");
            return R.ok(resp);
        }
        SysUser child = userMapper.selectById(parent.getBindUserId());
        if (child == null) {
            resp.put("bound", false);
            return R.ok(resp);
        }
        List<VolunteerPlan> plans = planMapper.selectList(Wrappers.<VolunteerPlan>lambdaQuery()
                .eq(VolunteerPlan::getUserId, child.getId())
                .orderByDesc(VolunteerPlan::getId));
        plans.forEach(p -> {
            Long c = itemMapper.selectCount(
                    Wrappers.<VolunteerItem>lambdaQuery().eq(VolunteerItem::getPlanId, p.getId()));
            p.setItemCount(c == null ? 0 : c.intValue());
        });
        resp.put("bound", true);
        resp.put("child", child);
        resp.put("plans", plans);
        return R.ok(resp);
    }

    /** 家长查看某个考生方案的条目（只读） */
    @GetMapping("/parent/plan")
    public R<Map<String, Object>> parentPlan(Long planId) {
        SysUser parent = userMapper.selectById(UserContext.userId());
        if (parent == null || parent.getBindUserId() == null) {
            throw BizException.forbidden("还没有绑定考生账号");
        }
        VolunteerPlan plan = planMapper.selectById(planId);
        if (plan == null || !plan.getUserId().equals(parent.getBindUserId())) {
            throw BizException.forbidden("只能查看绑定考生的志愿方案");
        }
        List<VolunteerItem> items = itemMapper.selectList(Wrappers.<VolunteerItem>lambdaQuery()
                .eq(VolunteerItem::getPlanId, planId)
                .orderByAsc(VolunteerItem::getSortNo));
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("plan", plan);
        resp.put("items", items);
        return R.ok(resp);
    }

    /** 教师页：本班学生填报进度 */
    @GetMapping("/teacher/students")
    public R<List<Map<String, Object>>> teacherStudents() {
        SysUser teacher = userMapper.selectById(UserContext.userId());
        var wrapper = Wrappers.<SysUser>lambdaQuery().eq(SysUser::getRole, "STUDENT");
        String className = teacher == null ? null : teacher.getClassName();
        boolean isAdmin = teacher != null && "ADMIN".equals(teacher.getRole());
        if (!isAdmin && className != null && !className.isBlank()) {
            wrapper.eq(SysUser::getClassName, className);
        }
        List<SysUser> students = userMapper.selectList(wrapper.orderByAsc(SysUser::getId));

        List<Long> ids = students.stream().map(SysUser::getId).toList();
        Map<Long, List<VolunteerPlan>> planMap = ids.isEmpty() ? Map.of()
                : planMapper.selectList(Wrappers.<VolunteerPlan>lambdaQuery().in(VolunteerPlan::getUserId, ids))
                .stream().collect(Collectors.groupingBy(VolunteerPlan::getUserId));

        List<Map<String, Object>> rows = new ArrayList<>();
        for (SysUser s : students) {
            List<VolunteerPlan> plans = planMap.getOrDefault(s.getId(), List.of());
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", s.getId());
            row.put("name", s.getRealName() == null ? s.getUsername() : s.getRealName());
            row.put("className", s.getClassName());
            row.put("score", s.getScore());
            row.put("rankNo", s.getRankNo());
            row.put("subjects", s.getSubjects());
            row.put("planCount", plans.size());
            row.put("submitted", !plans.isEmpty());
            row.put("plans", plans.stream().map(pl -> {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", pl.getId());
                m.put("name", pl.getName());
                return m;
            }).toList());
            row.put("lastPlanTime", plans.isEmpty() ? null
                    : plans.stream().map(VolunteerPlan::getCreatedAt).filter(java.util.Objects::nonNull)
                    .max(java.time.LocalDateTime::compareTo).orElse(null));
            rows.add(row);
        }
        return R.ok(rows);
    }

    /** 教师查看学生志愿条目（仅限本班学生） */
    @GetMapping("/teacher/plan")
    public R<Map<String, Object>> teacherPlan(Long planId) {
        SysUser teacher = userMapper.selectById(UserContext.userId());
        VolunteerPlan plan = planMapper.selectById(planId);
        if (plan == null) {
            throw BizException.notFound("方案不存在");
        }
        SysUser owner = userMapper.selectById(plan.getUserId());
        boolean isAdmin = teacher != null && "ADMIN".equals(teacher.getRole());
        if (!isAdmin) {
            String cls = teacher == null ? null : teacher.getClassName();
            if (owner == null || cls == null || !cls.equals(owner.getClassName())) {
                throw BizException.forbidden("只能查看本班学生的志愿方案");
            }
        }
        List<VolunteerItem> items = itemMapper.selectList(Wrappers.<VolunteerItem>lambdaQuery()
                .eq(VolunteerItem::getPlanId, planId)
                .orderByAsc(VolunteerItem::getSortNo));
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("plan", plan);
        resp.put("owner", owner);
        resp.put("items", items);
        return R.ok(resp);
    }

    /** 教师页：统计报表 */
    @GetMapping("/teacher/stats")
    public R<Map<String, Object>> teacherStats() {
        List<Map<String, Object>> rows = teacherStudents().getData();
        int total = rows.size();
        long submitted = rows.stream().filter(r -> Boolean.TRUE.equals(r.get("submitted"))).count();
        double avgScore = rows.stream().filter(r -> r.get("score") != null)
                .mapToInt(r -> (Integer) r.get("score")).average().orElse(0);
        double avgRank = rows.stream().filter(r -> r.get("rankNo") != null)
                .mapToInt(r -> (Integer) r.get("rankNo")).average().orElse(0);
        long totalPlans = rows.stream().mapToLong(r -> ((Integer) r.get("planCount"))).sum();

        Map<String, Long> subjectDist = rows.stream()
                .filter(r -> r.get("subjects") != null)
                .map(r -> {
                    String sub = (String) r.get("subjects");
                    return sub.contains("物理") ? "物理类" : "历史类";
                })
                .collect(Collectors.groupingBy(s -> s, LinkedHashMap::new, Collectors.counting()));

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("total", total);
        resp.put("submitted", submitted);
        resp.put("notSubmitted", total - submitted);
        resp.put("rate", total == 0 ? 0 : Math.round(submitted * 1000.0 / total) / 10.0);
        resp.put("avgScore", Math.round(avgScore * 10) / 10.0);
        resp.put("avgRank", Math.round(avgRank));
        resp.put("totalPlans", totalPlans);
        resp.put("subjectDist", subjectDist);
        return R.ok(resp);
    }
}
