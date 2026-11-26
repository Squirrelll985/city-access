package com.example.cloudmall.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.example.cloudmall.common.BizException;
import com.example.cloudmall.entity.Notice;
import com.example.cloudmall.mapper.NoticeMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class NoticeService {

    private final NoticeMapper noticeMapper;

    public List<Notice> listActive() {
        return noticeMapper.selectList(Wrappers.<Notice>lambdaQuery()
                .eq(Notice::getStatus, 1)
                .orderByDesc(Notice::getId)
                .last("limit 5"));
    }

    public List<Notice> listAll() {
        return noticeMapper.selectList(Wrappers.<Notice>lambdaQuery().orderByDesc(Notice::getId));
    }

    public void save(Notice notice) {
        if (notice.getTitle() == null || notice.getTitle().isBlank()) {
            throw new BizException("请填写公告标题");
        }
        if (notice.getStatus() == null) {
            notice.setStatus(1);
        }
        noticeMapper.insert(notice);
    }

    public void update(Notice notice) {
        if (notice.getId() == null || noticeMapper.selectById(notice.getId()) == null) {
            throw new BizException("公告不存在");
        }
        noticeMapper.updateById(notice);
    }

    public void delete(Long id) {
        noticeMapper.deleteById(id);
    }
}
