package com.material.platform.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.material.platform.common.BusinessException;
import com.material.platform.entity.*;
import com.material.platform.mapper.ExpExperimentTypeMapper;
import com.material.platform.mapper.ExpReportMapper;
import com.material.platform.mapper.ExpProjectMapper;
import com.material.platform.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class ReportService {

    private final ExpReportMapper reportMapper;
    private final ExpProjectMapper projectMapper;
    private final ExpExperimentTypeMapper typeMapper;
    private final ExpDataService expDataService;

    public Page<ExpReport> pageMine(int current, int size, String status) {
        Long uid = SecurityUtils.currentUserId();
        LambdaQueryWrapper<ExpReport> q = new LambdaQueryWrapper<ExpReport>().eq(ExpReport::getSubmitterId, uid);
        if (StringUtils.hasText(status)) {
            q.eq(ExpReport::getStatus, status);
        }
        q.orderByDesc(ExpReport::getUpdateTime);
        return reportMapper.selectPage(new Page<>(current, size), q);
    }

    public Page<ExpReport> pagePendingAudit(int current, int size) {
        return reportMapper.selectPage(new Page<>(current, size),
                new LambdaQueryWrapper<ExpReport>()
                        .eq(ExpReport::getStatus, "PENDING_AUDIT")
                        .orderByAsc(ExpReport::getSubmitTime));
    }

    public ExpReport getById(Long id) {
        return reportMapper.selectById(id);
    }

    public ExpReport getByIdOwner(Long id) {
        ExpReport r = reportMapper.selectById(id);
        if (r == null) {
            throw new BusinessException("报告不存在");
        }
        if (!SecurityUtils.currentUserId().equals(r.getSubmitterId())) {
            throw new BusinessException("无权查看");
        }
        return r;
    }

    @Transactional(rollbackFor = Exception.class)
    public ExpReport generateDraft(Long projectId) {
        ExpProject p = projectMapper.selectById(projectId);
        if (p == null || !p.getCreatorId().equals(SecurityUtils.currentUserId())) {
            throw new BusinessException("项目不存在或无权操作");
        }
        ExpExperimentType type = typeMapper.selectById(p.getExperimentTypeId());
        if (type == null) {
            throw new BusinessException("实验类型不存在");
        }
        List<ExpData> dataList = expDataService.listByProject(projectId);
        StringBuilder table = new StringBuilder("<table border='1'><tr><th>样本编号</th><th>批次</th><th>检测日期</th><th>动态字段</th><th>异常</th></tr>");
        for (ExpData d : dataList) {
            table.append("<tr><td>").append(esc(d.getSampleNo())).append("</td><td>")
                    .append(esc(d.getBatchNo())).append("</td><td>")
                    .append(d.getTestDate()).append("</td><td>")
                    .append(esc(d.getDataJson())).append("</td><td>")
                    .append(d.getIsAbnormal() != null && d.getIsAbnormal() == 1 ? "是" : "否")
                    .append("</td></tr>");
        }
        table.append("</table>");
        String tpl = type.getReportTemplate();
        if (!StringUtils.hasText(tpl)) {
            tpl = "<h2>{{projectName}}</h2><p>实验类型：{{typeName}}</p><p>项目编号：{{projectNo}}</p><section>{{dataTable}}</section><p>结论：（请补充）</p>";
        }
        String content = tpl.replace("{{projectName}}", esc(p.getProjectName()))
                .replace("{{typeName}}", esc(type.getTypeName()))
                .replace("{{projectNo}}", esc(p.getProjectNo()))
                .replace("{{dataTable}}", table.toString());
        ExpReport r = new ExpReport();
        r.setReportNo(genReportNo());
        r.setProjectId(projectId);
        r.setTitle(p.getProjectName() + " 实验报告");
        r.setContent(content);
        r.setStatus("DRAFT");
        r.setSubmitterId(SecurityUtils.currentUserId());
        reportMapper.insert(r);
        return r;
    }

    private String esc(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private String genReportNo() {
        String day = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        return "RPT" + day + ThreadLocalRandom.current().nextInt(1000, 9999);
    }

    @Transactional(rollbackFor = Exception.class)
    public void updateContent(ExpReport r) {
        ExpReport old = getByIdOwner(r.getId());
        if (!"DRAFT".equals(old.getStatus()) && !"REJECTED".equals(old.getStatus())) {
            throw new BusinessException("当前状态不可编辑");
        }
        old.setTitle(r.getTitle());
        old.setContent(r.getContent());
        reportMapper.updateById(old);
    }

    @Transactional(rollbackFor = Exception.class)
    public void submit(Long id) {
        ExpReport r = getByIdOwner(id);
        if (!"DRAFT".equals(r.getStatus()) && !"REJECTED".equals(r.getStatus())) {
            throw new BusinessException("不可提交");
        }
        r.setStatus("PENDING_AUDIT");
        r.setSubmitTime(LocalDateTime.now());
        r.setAuditOpinion(null);
        reportMapper.updateById(r);
    }
}
