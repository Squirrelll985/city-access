package com.campus.community.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.community.common.BusinessException;
import com.campus.community.common.PageResult;
import com.campus.community.dto.AuditDTO;
import com.campus.community.dto.SuggestionDTO;
import com.campus.community.entity.Suggestion;
import com.campus.community.entity.SuggestionProcess;
import com.campus.community.entity.SysUser;
import com.campus.community.mapper.SuggestionMapper;
import com.campus.community.mapper.SuggestionProcessMapper;
import com.campus.community.mapper.SysUserMapper;
import com.campus.community.security.SecurityUtils;
import com.campus.community.service.SuggestionService;
import com.campus.community.vo.ProcessVO;
import com.campus.community.vo.SuggestionVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SuggestionServiceImpl implements SuggestionService {

    private final SuggestionMapper suggestionMapper;
    private final SuggestionProcessMapper processMapper;
    private final SysUserMapper userMapper;

    @Override
    public PageResult<SuggestionVO> list(String status, String category, String keyword, int page, int size) {
        LambdaQueryWrapper<Suggestion> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(status)) wrapper.eq(Suggestion::getStatus, status);
        if (StringUtils.hasText(category)) wrapper.eq(Suggestion::getCategory, category);
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(Suggestion::getTitle, keyword).or().like(Suggestion::getContent, keyword));
        }
        wrapper.orderByDesc(Suggestion::getCreateTime);
        Page<Suggestion> p = suggestionMapper.selectPage(new Page<>(page, size), wrapper);
        return PageResult.of(p.getRecords().stream().map(this::toVO).collect(Collectors.toList()),
                p.getTotal(), p.getCurrent(), p.getSize());
    }

    @Override
    public SuggestionVO getById(Long id) {
        Suggestion s = suggestionMapper.selectById(id);
        if (s == null) throw new BusinessException("建议不存在");
        SuggestionVO vo = toVO(s);
        List<SuggestionProcess> processes = processMapper.selectList(new LambdaQueryWrapper<SuggestionProcess>()
                .eq(SuggestionProcess::getSuggestionId, id).orderByAsc(SuggestionProcess::getCreateTime));
        vo.setProcesses(processes.stream().map(p -> {
            ProcessVO pv = new ProcessVO();
            BeanUtils.copyProperties(p, pv);
            SysUser op = userMapper.selectById(p.getOperatorId());
            if (op != null) pv.setOperatorName(op.getNickname());
            return pv;
        }).collect(Collectors.toList()));
        return vo;
    }

    @Override
    public void create(SuggestionDTO dto) {
        Suggestion s = new Suggestion();
        BeanUtils.copyProperties(dto, s);
        s.setUserId(getCurrentUserId());
        s.setStatus("PENDING");
        s.setPriority(dto.getPriority() != null ? dto.getPriority() : "NORMAL");
        suggestionMapper.insert(s);
        addProcess(s.getId(), "SUBMIT", "提交建议");
    }

    @Override
    public void update(Long id, SuggestionDTO dto) {
        Suggestion s = suggestionMapper.selectById(id);
        if (s == null) throw new BusinessException("建议不存在");
        if (StringUtils.hasText(dto.getTitle())) s.setTitle(dto.getTitle());
        if (StringUtils.hasText(dto.getContent())) s.setContent(dto.getContent());
        if (StringUtils.hasText(dto.getCategory())) s.setCategory(dto.getCategory());
        if (StringUtils.hasText(dto.getPriority())) s.setPriority(dto.getPriority());
        suggestionMapper.updateById(s);
    }

    @Override
    public void delete(Long id) {
        suggestionMapper.deleteById(id);
        processMapper.delete(new LambdaQueryWrapper<SuggestionProcess>().eq(SuggestionProcess::getSuggestionId, id));
    }

    @Override
    public void audit(Long id, AuditDTO dto) {
        Suggestion s = suggestionMapper.selectById(id);
        if (s == null) throw new BusinessException("建议不存在");
        s.setStatus(dto.getStatus());
        s.setAuditResult(dto.getAuditResult());
        s.setAuditRemark(dto.getAuditRemark());
        s.setAuditorId(getCurrentUserId());
        s.setAuditTime(LocalDateTime.now());
        suggestionMapper.updateById(s);
        addProcess(id, dto.getStatus(), dto.getAuditRemark() != null ? dto.getAuditRemark() : dto.getAuditResult());
    }

    @Override
    public void updateStatus(Long id, String status, String remark) {
        Suggestion s = suggestionMapper.selectById(id);
        if (s == null) throw new BusinessException("建议不存在");
        s.setStatus(status);
        suggestionMapper.updateById(s);
        addProcess(id, status, remark);
    }

    @Override
    public PageResult<SuggestionVO> mySuggestions(int page, int size) {
        Page<Suggestion> p = suggestionMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<Suggestion>().eq(Suggestion::getUserId, getCurrentUserId())
                        .orderByDesc(Suggestion::getCreateTime));
        return PageResult.of(p.getRecords().stream().map(this::toVO).collect(Collectors.toList()),
                p.getTotal(), p.getCurrent(), p.getSize());
    }

    private void addProcess(Long suggestionId, String action, String desc) {
        SuggestionProcess p = new SuggestionProcess();
        p.setSuggestionId(suggestionId);
        p.setOperatorId(getCurrentUserId());
        p.setAction(action);
        p.setDescription(desc);
        processMapper.insert(p);
    }

    private SuggestionVO toVO(Suggestion s) {
        SuggestionVO vo = new SuggestionVO();
        BeanUtils.copyProperties(s, vo);
        SysUser user = userMapper.selectById(s.getUserId());
        if (user != null) vo.setUserName(user.getNickname());
        if (s.getAuditorId() != null) {
            SysUser auditor = userMapper.selectById(s.getAuditorId());
            if (auditor != null) vo.setAuditorName(auditor.getNickname());
        }
        return vo;
    }

    private Long getCurrentUserId() {
        return userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, SecurityUtils.getCurrentUsername())).getId();
    }
}
