package com.campus.community.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.community.common.BusinessException;
import com.campus.community.common.PageResult;
import com.campus.community.dto.NoticeDTO;
import com.campus.community.entity.Notice;
import com.campus.community.entity.SysUser;
import com.campus.community.mapper.NoticeMapper;
import com.campus.community.mapper.SysUserMapper;
import com.campus.community.security.SecurityUtils;
import com.campus.community.service.NoticeService;
import com.campus.community.vo.NoticeVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class NoticeServiceImpl implements NoticeService {

    private final NoticeMapper noticeMapper;
    private final SysUserMapper userMapper;

    @Override
    public PageResult<NoticeVO> list(String keyword, int page, int size) {
        LambdaQueryWrapper<Notice> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Notice::getStatus, 1);
        if (StringUtils.hasText(keyword)) wrapper.like(Notice::getTitle, keyword);
        wrapper.orderByDesc(Notice::getIsTop).orderByDesc(Notice::getCreateTime);
        Page<Notice> p = noticeMapper.selectPage(new Page<>(page, size), wrapper);
        return PageResult.of(p.getRecords().stream().map(this::toVO).collect(Collectors.toList()),
                p.getTotal(), p.getCurrent(), p.getSize());
    }

    @Override
    public NoticeVO getById(Long id) {
        Notice notice = noticeMapper.selectById(id);
        if (notice == null) throw new BusinessException("公告不存在");
        return toVO(notice);
    }

    @Override
    public void create(NoticeDTO dto) {
        Notice notice = new Notice();
        BeanUtils.copyProperties(dto, notice);
        notice.setPublisherId(getCurrentUserId());
        if (notice.getStatus() == null) notice.setStatus(1);
        if (notice.getIsTop() == null) notice.setIsTop(0);
        noticeMapper.insert(notice);
    }

    @Override
    public void update(Long id, NoticeDTO dto) {
        Notice notice = noticeMapper.selectById(id);
        if (notice == null) throw new BusinessException("公告不存在");
        if (StringUtils.hasText(dto.getTitle())) notice.setTitle(dto.getTitle());
        if (StringUtils.hasText(dto.getContent())) notice.setContent(dto.getContent());
        if (dto.getCoverImage() != null) notice.setCoverImage(dto.getCoverImage());
        if (dto.getIsTop() != null) notice.setIsTop(dto.getIsTop());
        if (dto.getStatus() != null) notice.setStatus(dto.getStatus());
        noticeMapper.updateById(notice);
    }

    @Override
    public void delete(Long id) {
        noticeMapper.deleteById(id);
    }

    @Override
    public void top(Long id, Integer isTop) {
        Notice notice = noticeMapper.selectById(id);
        notice.setIsTop(isTop);
        noticeMapper.updateById(notice);
    }

    private NoticeVO toVO(Notice notice) {
        NoticeVO vo = new NoticeVO();
        BeanUtils.copyProperties(notice, vo);
        if (notice.getContent() != null && notice.getContent().length() > 100) {
            vo.setSummary(notice.getContent().substring(0, 100) + "...");
        } else {
            vo.setSummary(notice.getContent());
        }
        SysUser publisher = userMapper.selectById(notice.getPublisherId());
        if (publisher != null) vo.setPublisherName(publisher.getNickname());
        return vo;
    }

    private Long getCurrentUserId() {
        return userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, SecurityUtils.getCurrentUsername())).getId();
    }
}
