package com.material.platform.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.material.platform.common.BusinessException;
import com.material.platform.entity.ExpProject;
import com.material.platform.mapper.ExpProjectMapper;
import com.material.platform.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class ProjectService {

    private final ExpProjectMapper projectMapper;

    public Page<ExpProject> pageForExperimenter(int current, int size, String projectName,
                                                Long experimentTypeId, String status,
                                                LocalDateTime start, LocalDateTime end) {
        Long uid = SecurityUtils.currentUserId();
        LambdaQueryWrapper<ExpProject> q = baseQuery(projectName, experimentTypeId, status, start, end);
        q.eq(ExpProject::getCreatorId, uid);
        q.orderByDesc(ExpProject::getUpdateTime);
        return projectMapper.selectPage(new Page<>(current, size), q);
    }

    public Page<ExpProject> pageForAuditor(int current, int size, String projectName,
                                           Long experimentTypeId, String status,
                                           LocalDateTime start, LocalDateTime end) {
        LambdaQueryWrapper<ExpProject> q = baseQuery(projectName, experimentTypeId, status, start, end);
        q.orderByDesc(ExpProject::getUpdateTime);
        return projectMapper.selectPage(new Page<>(current, size), q);
    }

    public Page<ExpProject> pagePendingProjectAudit(int current, int size) {
        LambdaQueryWrapper<ExpProject> q = new LambdaQueryWrapper<>();
        q.eq(ExpProject::getStatus, "PENDING_AUDIT");
        q.orderByAsc(ExpProject::getSubmitTime);
        return projectMapper.selectPage(new Page<>(current, size), q);
    }

    private LambdaQueryWrapper<ExpProject> baseQuery(String projectName, Long experimentTypeId, String status,
                                                     LocalDateTime start, LocalDateTime end) {
        LambdaQueryWrapper<ExpProject> q = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(projectName)) {
            q.like(ExpProject::getProjectName, projectName);
        }
        if (experimentTypeId != null) {
            q.eq(ExpProject::getExperimentTypeId, experimentTypeId);
        }
        if (StringUtils.hasText(status)) {
            q.eq(ExpProject::getStatus, status);
        }
        if (start != null) {
            q.ge(ExpProject::getCreateTime, start);
        }
        if (end != null) {
            q.le(ExpProject::getCreateTime, end);
        }
        return q;
    }

    public ExpProject getById(Long id) {
        return projectMapper.selectById(id);
    }

    public ExpProject getByIdForExperimenter(Long id) {
        ExpProject p = projectMapper.selectById(id);
        if (p == null) {
            throw new BusinessException("项目不存在");
        }
        if (!p.getCreatorId().equals(SecurityUtils.currentUserId())) {
            throw new BusinessException("只能查看自己的项目");
        }
        return p;
    }

    @Transactional(rollbackFor = Exception.class)
    public ExpProject create(ExpProject p) {
        p.setId(null);
        p.setCreatorId(SecurityUtils.currentUserId());
        p.setStatus("DRAFT");
        p.setArchiveFlag(0);
        p.setProjectNo(genProjectNo());
        projectMapper.insert(p);
        return p;
    }

    @Transactional(rollbackFor = Exception.class)
    public void updateForOwner(ExpProject p) {
        ExpProject old = getByIdForExperimenter(p.getId());
        if ("ARCHIVED".equals(old.getStatus())) {
            throw new BusinessException("已归档不可编辑");
        }
        old.setProjectName(p.getProjectName());
        old.setExperimentTypeId(p.getExperimentTypeId());
        old.setDescription(p.getDescription());
        if ("DRAFT".equals(old.getStatus()) || "REJECTED".equals(old.getStatus())) {
            // 允许编辑后保持可提交状态
        }
        projectMapper.updateById(old);
    }

    @Transactional(rollbackFor = Exception.class)
    public void submitProject(Long id) {
        ExpProject p = getByIdForExperimenter(id);
        if (!"DRAFT".equals(p.getStatus()) && !"REJECTED".equals(p.getStatus())) {
            throw new BusinessException("当前状态不可提交审核");
        }
        p.setStatus("PENDING_AUDIT");
        p.setSubmitTime(LocalDateTime.now());
        projectMapper.updateById(p);
    }

    @Transactional(rollbackFor = Exception.class)
    public void archive(Long id) {
        ExpProject p = getByIdForExperimenter(id);
        if (!"APPROVED".equals(p.getStatus())) {
            throw new BusinessException("仅审核通过的项目可归档");
        }
        p.setStatus("ARCHIVED");
        p.setArchiveFlag(1);
        projectMapper.updateById(p);
    }

    private String genProjectNo() {
        String day = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        int rnd = ThreadLocalRandom.current().nextInt(1000, 9999);
        return "PRJ" + day + rnd;
    }
}
