package com.material.platform.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.material.platform.entity.ExpAuditRecord;
import com.material.platform.entity.ExpData;
import com.material.platform.entity.ExpExperimentType;
import com.material.platform.entity.ExpProject;
import com.material.platform.entity.ExpReport;
import com.material.platform.entity.SysUser;
import com.material.platform.mapper.ExpAuditRecordMapper;
import com.material.platform.mapper.ExpDataMapper;
import com.material.platform.mapper.ExpExperimentTypeMapper;
import com.material.platform.mapper.ExpProjectMapper;
import com.material.platform.mapper.ExpReportMapper;
import com.material.platform.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 演示业务：在已有用户/实验类型基础上，自动写入若干项目、实验数据、报告与审核记录。
 * 第一批：无 DEMO- 项目时写入 PRJ-001～003；第二批：无 PRJ-004 时扩展更多场景数据。
 */
@Slf4j
@Component
@Order(20)
@RequiredArgsConstructor
public class SampleBusinessDataRunner implements ApplicationRunner {

    private final SysUserMapper userMapper;
    private final ExpExperimentTypeMapper typeMapper;
    private final ExpProjectMapper projectMapper;
    private final ExpDataMapper dataMapper;
    private final ExpReportMapper reportMapper;
    private final ExpAuditRecordMapper auditRecordMapper;
    private final ObjectMapper objectMapper;

    @Override
    public void run(ApplicationArguments args) throws Exception {
        long demoCount = projectMapper.selectCount(new LambdaQueryWrapper<ExpProject>().likeRight(ExpProject::getProjectNo, "DEMO-"));
        if (demoCount == 0) {
            seedFirstBatch();
        }
        if (projectMapper.selectCount(new LambdaQueryWrapper<ExpProject>().eq(ExpProject::getProjectNo, "DEMO-PRJ-004")) == 0) {
            seedSecondBatch();
        }
    }

    private void seedFirstBatch() throws JsonProcessingException {
        SysUser exp = userMapper.selectOne(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, "exp"));
        if (exp == null) {
            exp = userMapper.selectOne(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, "experimenter"));
        }
        if (exp == null) {
            log.warn("未找到实验人员账号(exp)，跳过演示数据");
            return;
        }
        ExpExperimentType t = typeMapper.selectOne(new LambdaQueryWrapper<ExpExperimentType>().last("LIMIT 1"));
        if (t == null) {
            log.warn("无实验类型，跳过演示数据");
            return;
        }
        Long typeId = t.getId();
        Long uid = exp.getId();

        ExpProject p1 = new ExpProject();
        p1.setProjectNo("DEMO-PRJ-001");
        p1.setProjectName("铝合金6061-T6时效硬化曲线");
        p1.setExperimentTypeId(typeId);
        p1.setCreatorId(uid);
        p1.setDescription("开题演示：固溶后不同时效时间下的室温拉伸性能标定，用于课程设计答辩展示。");
        p1.setStatus("DRAFT");
        p1.setArchiveFlag(0);
        projectMapper.insert(p1);

        ExpProject p2 = new ExpProject();
        p2.setProjectNo("DEMO-PRJ-002");
        p2.setProjectName("Q345B结构钢复检批次");
        p2.setExperimentTypeId(typeId);
        p2.setCreatorId(uid);
        p2.setDescription("工程委托复检：同一炉批号多根试样对比，已提交审核。");
        p2.setStatus("PENDING_AUDIT");
        p2.setSubmitTime(LocalDateTime.now().minusDays(2));
        p2.setArchiveFlag(0);
        projectMapper.insert(p2);

        ExpProject p3 = new ExpProject();
        p3.setProjectNo("DEMO-PRJ-003");
        p3.setProjectName("弹簧钢盘条抗拉快速标定");
        p3.setExperimentTypeId(typeId);
        p3.setCreatorId(uid);
        p3.setDescription("已审核通过示例项目，含多组数据便于图表与报告演示。");
        p3.setStatus("APPROVED");
        p3.setSubmitTime(LocalDateTime.now().minusDays(7));
        p3.setArchiveFlag(0);
        projectMapper.insert(p3);

        insertData(p1.getId(), uid, "AL-01", "B2026-04-A", LocalDate.of(2026, 4, 1), 20, 312, 14.2, 0, null, "时效 2h");
        insertData(p1.getId(), uid, "AL-02", "B2026-04-A", LocalDate.of(2026, 4, 1), 150, 355, 16.8, 0, null, "时效 6h");
        insertData(p1.getId(), uid, "AL-03", "B2026-04-A", LocalDate.of(2026, 4, 2), 180, 368, 17.5, 0, null, "时效 8h");
        insertData(p1.getId(), uid, "AL-04", "B2026-04-A", LocalDate.of(2026, 4, 2), 190, 372, 17.9, 0, null, "时效 10h");
        insertData(p1.getId(), uid, "AL-05", "B2026-04-B", LocalDate.of(2026, 4, 3), 25, 318, 14.5, 0, null, "对照组");

        insertData(p2.getId(), uid, "QS-101", "RQ-03", LocalDate.of(2026, 3, 28), 25, 510, 21.0, 0, null, null);
        insertData(p2.getId(), uid, "QS-102", "RQ-03", LocalDate.of(2026, 3, 28), 25, 505, 20.8, 0, null, null);
        insertData(p2.getId(), uid, "QS-103", "RQ-03", LocalDate.of(2026, 3, 29), 25, 280, 11.2, 1, "强度明显偏离同批，疑似混料", null);

        insertData(p3.getId(), uid, "SP-01", "YG-2026-1", LocalDate.of(2026, 3, 15), 25, 1280, 9.2, 0, null, null);
        insertData(p3.getId(), uid, "SP-02", "YG-2026-1", LocalDate.of(2026, 3, 15), 25, 1295, 9.5, 0, null, null);
        insertData(p3.getId(), uid, "SP-03", "YG-2026-1", LocalDate.of(2026, 3, 16), 25, 1310, 9.8, 0, null, null);
        insertData(p3.getId(), uid, "SP-04", "YG-2026-2", LocalDate.of(2026, 3, 16), 25, 1265, 9.0, 0, null, null);

        String reportContent = "<h2>弹簧钢盘条抗拉快速标定 — 阶段报告（演示）</h2>"
                + "<p><b>项目编号：</b>DEMO-PRJ-003</p>"
                + "<p><b>结论摘要：</b>四组试样在室温下抗拉强度 1265～1310 MPa，延伸率 9.0%～9.8%，离散较小，满足快速标定要求。</p>"
                + "<p><i>（此为系统演示数据，可直接编辑后提交审核。）</i></p>";

        ExpReport r = new ExpReport();
        r.setReportNo("DEMO-RPT-001");
        r.setProjectId(p3.getId());
        r.setTitle("弹簧钢盘条抗拉标定 — 演示报告");
        r.setContent(reportContent);
        r.setStatus("DRAFT");
        r.setSubmitterId(uid);
        reportMapper.insert(r);

        log.info("已写入演示业务数据（第一批）：3 个项目、多条实验数据、1 份报告草稿（登录 exp 查看）");
    }

    private void seedSecondBatch() throws JsonProcessingException {
        SysUser exp = userMapper.selectOne(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, "exp"));
        if (exp == null) {
            exp = userMapper.selectOne(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, "experimenter"));
        }
        SysUser audit = userMapper.selectOne(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, "audit"));
        if (audit == null) {
            audit = userMapper.selectOne(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, "auditor"));
        }
        ExpExperimentType t = typeMapper.selectOne(new LambdaQueryWrapper<ExpExperimentType>().last("LIMIT 1"));
        if (exp == null || t == null) {
            log.warn("第二批演示数据跳过：缺少实验账号或实验类型");
            return;
        }
        Long typeId = t.getId();
        Long uid = exp.getId();
        Long auditId = audit != null ? audit.getId() : null;

        ExpProject p3 = projectMapper.selectOne(new LambdaQueryWrapper<ExpProject>().eq(ExpProject::getProjectNo, "DEMO-PRJ-003"));
        if (p3 != null && auditId != null
                && auditRecordMapper.selectCount(new LambdaQueryWrapper<ExpAuditRecord>()
                .eq(ExpAuditRecord::getProjectId, p3.getId())
                .eq(ExpAuditRecord::getTargetType, "PROJECT")) == 0) {
            ExpAuditRecord back = new ExpAuditRecord();
            back.setTargetType("PROJECT");
            back.setProjectId(p3.getId());
            back.setAuditorId(auditId);
            back.setAuditResult("APPROVE");
            back.setAuditOpinion("演示：资料齐全，同意立项。");
            back.setAuditTime(LocalDateTime.now().minusDays(6));
            auditRecordMapper.insert(back);
        }

        ExpProject p4 = new ExpProject();
        p4.setProjectNo("DEMO-PRJ-004");
        p4.setProjectName("钛合金TC4热处理工艺验证");
        p4.setExperimentTypeId(typeId);
        p4.setCreatorId(uid);
        p4.setDescription("第二批演示：固溶+时效参数对显微硬度与强度的影响，已通过项目审核。");
        p4.setStatus("APPROVED");
        p4.setSubmitTime(LocalDateTime.now().minusDays(5));
        p4.setArchiveFlag(0);
        projectMapper.insert(p4);

        if (auditId != null) {
            ExpAuditRecord ar4 = new ExpAuditRecord();
            ar4.setTargetType("PROJECT");
            ar4.setProjectId(p4.getId());
            ar4.setAuditorId(auditId);
            ar4.setAuditResult("APPROVE");
            ar4.setAuditOpinion("工艺窗口合理，同意开展后续实验。");
            ar4.setAuditTime(LocalDateTime.now().minusDays(4));
            auditRecordMapper.insert(ar4);
        }

        insertData(p4.getId(), uid, "TC4-A1", "HX-2026-01", LocalDate.of(2026, 3, 20), 25, 985, 12.1, 0, null, "时效 4h");
        insertData(p4.getId(), uid, "TC4-A2", "HX-2026-01", LocalDate.of(2026, 3, 21), 25, 1002, 12.4, 0, null, "时效 6h");
        insertData(p4.getId(), uid, "TC4-A3", "HX-2026-02", LocalDate.of(2026, 3, 22), 25, 995, 12.0, 0, null, "对照炉次");

        String r2html = "<h2>钛合金 TC4 热处理验证 — 中期报告</h2><p>本报告汇总了三炉试样在标准热处理制度下的力学性能，对比了时效时间对强度的影响。</p>";
        ExpReport r2 = new ExpReport();
        r2.setReportNo("DEMO-RPT-002");
        r2.setProjectId(p4.getId());
        r2.setTitle("TC4 热处理验证 — 中期报告（待审）");
        r2.setContent(r2html);
        r2.setStatus("PENDING_AUDIT");
        r2.setSubmitterId(uid);
        r2.setSubmitTime(LocalDateTime.now().minusDays(1));
        reportMapper.insert(r2);

        ExpProject p5 = new ExpProject();
        p5.setProjectNo("DEMO-PRJ-005");
        p5.setProjectName("黄铜棒材退火工艺摸底");
        p5.setExperimentTypeId(typeId);
        p5.setCreatorId(uid);
        p5.setDescription("第二批演示：退火温度梯度试验，当前待项目审核。");
        p5.setStatus("PENDING_AUDIT");
        p5.setSubmitTime(LocalDateTime.now().minusHours(18));
        p5.setArchiveFlag(0);
        projectMapper.insert(p5);
        insertData(p5.getId(), uid, "H62-R1", "HP-26A", LocalDate.of(2026, 4, 2), 25, 385, 38.0, 0, null, "600℃/1h");
        insertData(p5.getId(), uid, "H62-R2", "HP-26A", LocalDate.of(2026, 4, 3), 25, 372, 40.2, 0, null, "650℃/1h");

        ExpProject p6 = new ExpProject();
        p6.setProjectNo("DEMO-PRJ-006");
        p6.setProjectName("镁合金挤压材批次异常复核（演示驳回）");
        p6.setExperimentTypeId(typeId);
        p6.setCreatorId(uid);
        p6.setDescription("试样标识与委托单不一致，演示项目驳回场景。");
        p6.setStatus("REJECTED");
        p6.setSubmitTime(LocalDateTime.now().minusDays(3));
        p6.setArchiveFlag(0);
        projectMapper.insert(p6);
        insertData(p6.getId(), uid, "AZ-ERR-1", "MG-VOID", LocalDate.of(2026, 3, 25), 25, 210, 8.0, 1, "标识与炉号不符", null);

        if (auditId != null) {
            ExpAuditRecord rej = new ExpAuditRecord();
            rej.setTargetType("PROJECT");
            rej.setProjectId(p6.getId());
            rej.setAuditorId(auditId);
            rej.setAuditResult("REJECT");
            rej.setAuditOpinion("试样追溯信息不完整，请更正后重新提交。");
            rej.setAuditTime(LocalDateTime.now().minusDays(2));
            auditRecordMapper.insert(rej);
        }

        if (p3 != null && auditId != null) {
            String r3html = "<h2>弹簧钢盘条 — 正式结论（演示已通过）</h2><p>数据表明批次稳定，建议归档。</p>";
            ExpReport r3 = new ExpReport();
            r3.setReportNo("DEMO-RPT-003");
            r3.setProjectId(p3.getId());
            r3.setTitle("弹簧钢盘条抗拉标定 — 正式结论");
            r3.setContent(r3html);
            r3.setStatus("APPROVED");
            r3.setSubmitterId(uid);
            r3.setSubmitTime(LocalDateTime.now().minusDays(4));
            r3.setAuditOpinion("结论清晰，同意归档。");
            reportMapper.insert(r3);

            ExpAuditRecord rr = new ExpAuditRecord();
            rr.setTargetType("REPORT");
            rr.setReportId(r3.getId());
            rr.setProjectId(p3.getId());
            rr.setAuditorId(auditId);
            rr.setAuditResult("APPROVE");
            rr.setAuditOpinion("结论清晰，同意归档。");
            rr.setAuditTime(LocalDateTime.now().minusDays(3));
            auditRecordMapper.insert(rr);
        }

        log.info("已写入演示业务数据（第二批）：扩展项目/报告/审核记录，便于统计与审核演示");
    }

    private void insertData(Long projectId, Long userId, String sample, String batch, LocalDate date,
                            double temp, double strength, double elong, int abnormal, String abnormalDesc, String remark)
            throws JsonProcessingException {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("temperature", temp);
        m.put("tensile_strength", strength);
        m.put("elongation", elong);
        ExpData d = new ExpData();
        d.setProjectId(projectId);
        d.setSampleNo(sample);
        d.setBatchNo(batch);
        d.setTestDate(date);
        d.setDataJson(objectMapper.writeValueAsString(m));
        d.setIsAbnormal(abnormal);
        d.setAbnormalDesc(abnormalDesc);
        d.setInputUserId(userId);
        d.setInputTime(LocalDateTime.now());
        d.setRemark(remark);
        dataMapper.insert(d);
    }
}
