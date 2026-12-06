package com.material.platform.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.material.platform.common.BusinessException;
import com.material.platform.entity.*;
import com.material.platform.mapper.ExpAuditRecordMapper;
import com.material.platform.mapper.ExpDataMapper;
import com.material.platform.mapper.ExpExperimentTypeMapper;
import com.material.platform.mapper.ExpProjectMapper;
import com.material.platform.mapper.ExpReportMapper;
import com.material.platform.mapper.SysUserMapper;
import com.material.platform.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AuditService {

    private final ExpProjectMapper projectMapper;
    private final ExpReportMapper reportMapper;
    private final ExpAuditRecordMapper auditRecordMapper;
    private final ExpDataMapper dataMapper;
    private final SysUserMapper userMapper;
    private final ExpExperimentTypeMapper experimentTypeMapper;

    @Transactional(rollbackFor = Exception.class)
    public void auditProject(Long projectId, boolean approve, String opinion) {
        ExpProject p = projectMapper.selectById(projectId);
        if (p == null || !"PENDING_AUDIT".equals(p.getStatus())) {
            throw new BusinessException("项目状态不可审核");
        }
        Long auditorId = SecurityUtils.currentUserId();
        p.setStatus(approve ? "APPROVED" : "REJECTED");
        projectMapper.updateById(p);
        ExpAuditRecord rec = new ExpAuditRecord();
        rec.setTargetType("PROJECT");
        rec.setProjectId(projectId);
        rec.setAuditorId(auditorId);
        rec.setAuditResult(approve ? "APPROVE" : "REJECT");
        rec.setAuditOpinion(opinion);
        rec.setAuditTime(LocalDateTime.now());
        auditRecordMapper.insert(rec);
    }

    @Transactional(rollbackFor = Exception.class)
    public void auditReport(Long reportId, boolean approve, String opinion) {
        ExpReport r = reportMapper.selectById(reportId);
        if (r == null || !"PENDING_AUDIT".equals(r.getStatus())) {
            throw new BusinessException("报告状态不可审核");
        }
        Long auditorId = SecurityUtils.currentUserId();
        r.setStatus(approve ? "APPROVED" : "REJECTED");
        r.setAuditOpinion(opinion);
        reportMapper.updateById(r);
        ExpAuditRecord rec = new ExpAuditRecord();
        rec.setTargetType("REPORT");
        rec.setReportId(reportId);
        rec.setProjectId(r.getProjectId());
        rec.setAuditorId(auditorId);
        rec.setAuditResult(approve ? "APPROVE" : "REJECT");
        rec.setAuditOpinion(opinion);
        rec.setAuditTime(LocalDateTime.now());
        auditRecordMapper.insert(rec);
    }

    @Transactional(rollbackFor = Exception.class)
    public void markDataAbnormal(Long dataId, boolean abnormal, String desc) {
        ExpData d = dataMapper.selectById(dataId);
        if (d == null) {
            throw new BusinessException("数据不存在");
        }
        d.setIsAbnormal(abnormal ? 1 : 0);
        d.setAbnormalDesc(abnormal ? desc : null);
        dataMapper.updateById(d);
    }

    public com.baomidou.mybatisplus.extension.plugins.pagination.Page<ExpAuditRecord> pageHistory(int current, int size) {
        return auditRecordMapper.selectPage(
                new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(current, size),
                new LambdaQueryWrapper<ExpAuditRecord>().orderByDesc(ExpAuditRecord::getAuditTime));
    }

    /** 审核侧项目详情：含创建人、类型、数据统计 */
    public Map<String, Object> projectAuditDetail(Long projectId) {
        ExpProject p = projectMapper.selectById(projectId);
        if (p == null) {
            throw new BusinessException("项目不存在");
        }
        Map<String, Object> m = new HashMap<>();
        m.put("project", p);
        SysUser creator = p.getCreatorId() != null ? userMapper.selectById(p.getCreatorId()) : null;
        m.put("creatorName", creator != null ? (creator.getRealName() != null ? creator.getRealName() : creator.getUsername()) : "—");
        ExpExperimentType type = p.getExperimentTypeId() != null ? experimentTypeMapper.selectById(p.getExperimentTypeId()) : null;
        m.put("typeName", type != null ? type.getTypeName() : "—");
        long dataCnt = dataMapper.selectCount(new LambdaQueryWrapper<ExpData>().eq(ExpData::getProjectId, projectId));
        long abnormalCnt = dataMapper.selectCount(new LambdaQueryWrapper<ExpData>().eq(ExpData::getProjectId, projectId).eq(ExpData::getIsAbnormal, 1));
        m.put("dataCount", dataCnt);
        m.put("abnormalCount", abnormalCnt);
        return m;
    }
}
