package com.material.platform.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.material.platform.entity.ExpAuditRecord;
import com.material.platform.entity.ExpData;
import com.material.platform.entity.ExpExperimentType;
import com.material.platform.entity.ExpProject;
import com.material.platform.entity.ExpReport;
import com.material.platform.entity.SysRole;
import com.material.platform.entity.SysUserRole;
import com.material.platform.mapper.ExpAuditRecordMapper;
import com.material.platform.mapper.ExpDataMapper;
import com.material.platform.mapper.ExpExperimentTypeMapper;
import com.material.platform.mapper.ExpProjectMapper;
import com.material.platform.mapper.ExpReportMapper;
import com.material.platform.mapper.SysRoleMapper;
import com.material.platform.mapper.SysUserMapper;
import com.material.platform.mapper.SysUserRoleMapper;
import com.material.platform.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StatisticsService {

    private final ExpProjectMapper projectMapper;
    private final ExpReportMapper reportMapper;
    private final ExpDataMapper dataMapper;
    private final ExpAuditRecordMapper auditRecordMapper;
    private final ExpExperimentTypeMapper experimentTypeMapper;
    private final SysRoleMapper roleMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final SysUserMapper userMapper;

    public Map<String, Object> auditorDashboard() {
        Map<String, Object> m = new HashMap<>();
        long pendingProj = projectMapper.selectCount(new LambdaQueryWrapper<ExpProject>()
                .eq(ExpProject::getStatus, "PENDING_AUDIT"));
        m.put("pendingProjectCount", pendingProj);

        long pendingReport = reportMapper.selectCount(new LambdaQueryWrapper<ExpReport>()
                .eq(ExpReport::getStatus, "PENDING_AUDIT"));
        m.put("pendingReportCount", pendingReport);

        List<ExpAuditRecord> projRecs = auditRecordMapper.selectList(new LambdaQueryWrapper<ExpAuditRecord>()
                .eq(ExpAuditRecord::getTargetType, "PROJECT"));
        m.put("projectApprovedCount", projRecs.stream().filter(r -> "APPROVE".equals(r.getAuditResult())).count());
        m.put("projectRejectedCount", projRecs.stream().filter(r -> "REJECT".equals(r.getAuditResult())).count());

        List<ExpAuditRecord> reportRecs = auditRecordMapper.selectList(new LambdaQueryWrapper<ExpAuditRecord>()
                .eq(ExpAuditRecord::getTargetType, "REPORT"));
        m.put("reportApprovedCount", reportRecs.stream().filter(r -> "APPROVE".equals(r.getAuditResult())).count());
        m.put("reportRejectedCount", reportRecs.stream().filter(r -> "REJECT".equals(r.getAuditResult())).count());

        Map<String, Long> byTypeId = projectMapper.selectList(new LambdaQueryWrapper<ExpProject>()
                        .eq(ExpProject::getStatus, "APPROVED")).stream()
                .collect(Collectors.groupingBy(p -> String.valueOf(p.getExperimentTypeId()), Collectors.counting()));
        m.put("approvedByExperimentType", byTypeId);

        Map<String, Long> byTypeNames = projectMapper.selectList(new LambdaQueryWrapper<ExpProject>()
                        .eq(ExpProject::getStatus, "APPROVED")).stream()
                .collect(Collectors.groupingBy(p -> typeName(p.getExperimentTypeId()), Collectors.counting()));
        List<Map<String, Object>> byTypeChart = new ArrayList<>();
        byTypeNames.forEach((name, cnt) -> {
            Map<String, Object> item = new HashMap<>();
            item.put("name", name);
            item.put("value", cnt);
            byTypeChart.add(item);
        });
        m.put("approvedProjectsByTypeChart", byTypeChart);

        LocalDateTime since30 = LocalDateTime.now().minusDays(30);
        long myAudits = auditRecordMapper.selectCount(new LambdaQueryWrapper<ExpAuditRecord>()
                .eq(ExpAuditRecord::getAuditorId, SecurityUtils.currentUserId())
                .ge(ExpAuditRecord::getAuditTime, since30));
        m.put("myAuditCountLast30Days", myAudits);

        return m;
    }

    public Map<String, Object> adminDashboard() {
        Map<String, Object> m = new HashMap<>();
        m.put("totalUsers", userMapper.selectCount(new LambdaQueryWrapper<>()));

        List<Map<String, Object>> usersByRole = new ArrayList<>();
        List<SysRole> roles = roleMapper.selectList(new LambdaQueryWrapper<>());
        for (SysRole r : roles) {
            long c = userRoleMapper.selectCount(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getRoleId, r.getId()));
            if (c > 0) {
                Map<String, Object> i = new HashMap<>();
                String label = r.getRoleName() != null && !r.getRoleName().isBlank() ? r.getRoleName() : r.getRoleCode();
                i.put("name", label);
                i.put("value", c);
                usersByRole.add(i);
            }
        }
        m.put("usersByRoleChart", usersByRole);

        m.put("totalProjects", projectMapper.selectCount(new LambdaQueryWrapper<>()));
        m.put("totalReports", reportMapper.selectCount(new LambdaQueryWrapper<>()));
        m.put("totalDataRows", dataMapper.selectCount(new LambdaQueryWrapper<>()));
        m.put("abnormalDataRows", dataMapper.selectCount(new LambdaQueryWrapper<ExpData>().eq(ExpData::getIsAbnormal, 1)));

        m.put("projectsByStatusChart", countChart(projectMapper.selectList(new LambdaQueryWrapper<>()), ExpProject::getStatus, this::projectStatusLabel));
        m.put("reportsByStatusChart", countChart(reportMapper.selectList(new LambdaQueryWrapper<>()), ExpReport::getStatus, this::reportStatusLabel));

        List<Map<String, Object>> typeChart = new ArrayList<>();
        Map<Long, Long> typeCnt = projectMapper.selectList(new LambdaQueryWrapper<>()).stream()
                .filter(p -> p.getExperimentTypeId() != null)
                .collect(Collectors.groupingBy(ExpProject::getExperimentTypeId, Collectors.counting()));
        typeCnt.forEach((tid, cnt) -> {
            Map<String, Object> i = new HashMap<>();
            i.put("name", typeName(tid));
            i.put("value", cnt);
            typeChart.add(i);
        });
        m.put("projectsByExperimentTypeChart", typeChart);

        LocalDateTime since30 = LocalDateTime.now().minusDays(30);
        m.put("auditCountLast30Days", auditRecordMapper.selectCount(new LambdaQueryWrapper<ExpAuditRecord>()
                .ge(ExpAuditRecord::getAuditTime, since30)));

        return m;
    }

    private <T> List<Map<String, Object>> countChart(List<T> list, java.util.function.Function<T, String> statusFn,
                                                     java.util.function.Function<String, String> labelFn) {
        Map<String, Long> g = list.stream()
                .collect(Collectors.groupingBy(x -> {
                    String s = statusFn.apply(x);
                    return s != null ? s : "UNKNOWN";
                }, Collectors.counting()));
        List<Map<String, Object>> out = new ArrayList<>();
        g.forEach((k, v) -> {
            Map<String, Object> i = new HashMap<>();
            i.put("name", labelFn.apply(k));
            i.put("value", v);
            out.add(i);
        });
        return out;
    }

    private String typeName(Long typeId) {
        if (typeId == null) {
            return "未指定类型";
        }
        ExpExperimentType t = experimentTypeMapper.selectById(typeId);
        return t != null ? t.getTypeName() : ("类型#" + typeId);
    }

    private String projectStatusLabel(String s) {
        if (s == null) {
            return "未知";
        }
        return switch (s) {
            case "DRAFT" -> "草稿";
            case "PENDING_AUDIT" -> "待审核";
            case "APPROVED" -> "已通过";
            case "REJECTED" -> "已驳回";
            case "ARCHIVED" -> "已归档";
            default -> s;
        };
    }

    private String reportStatusLabel(String s) {
        if (s == null) {
            return "未知";
        }
        return switch (s) {
            case "DRAFT" -> "草稿";
            case "PENDING_AUDIT" -> "待审核";
            case "APPROVED" -> "已通过";
            case "REJECTED" -> "已驳回";
            default -> s;
        };
    }

    public Map<String, Object> auditRecordsByAuditor() {
        List<ExpAuditRecord> list = auditRecordMapper.selectList(new LambdaQueryWrapper<>());
        Map<Long, Long> byAuditor = list.stream()
                .collect(Collectors.groupingBy(ExpAuditRecord::getAuditorId, Collectors.counting()));
        Map<String, Object> m = new HashMap<>();
        m.put("byAuditor", byAuditor);
        return m;
    }
}
