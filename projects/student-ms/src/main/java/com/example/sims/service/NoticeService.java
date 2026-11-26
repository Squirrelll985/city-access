package com.example.sims.service;

import com.example.sims.common.BusinessException;
import com.example.sims.common.PageResult;
import com.example.sims.entity.Notice;
import com.example.sims.mapper.NoticeMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 通知公告业务
 */
@Service
public class NoticeService {

    private final NoticeMapper noticeMapper;

    public NoticeService(NoticeMapper noticeMapper) {
        this.noticeMapper = noticeMapper;
    }

    public PageResult<Notice> page(String keyword, Integer status, int page, int size) {
        int offset = (page - 1) * size;
        List<Notice> list = noticeMapper.search(keyword, status, offset, size);
        long total = noticeMapper.countSearch(keyword, status);
        return new PageResult<>(total, list, page, size);
    }

    public Notice getById(Integer id) {
        Notice notice = noticeMapper.findById(id);
        if (notice == null) {
            throw new BusinessException("公告不存在或已被删除");
        }
        return notice;
    }

    public List<Notice> latest(int limit) {
        return noticeMapper.findLatest(limit);
    }

    public void create(Notice notice, String publisher) {
        notice.setPublisher(publisher);
        notice.setPublishTime(LocalDateTime.now());
        notice.setStatus(notice.getStatus() == null ? 1 : notice.getStatus());
        notice.setCreateTime(LocalDateTime.now());
        noticeMapper.insert(notice);
    }

    public void update(Notice notice) {
        getById(notice.getId());
        if (notice.getStatus() == null) {
            notice.setStatus(1);
        }
        if (notice.getPublishTime() == null) {
            notice.setPublishTime(LocalDateTime.now());
        }
        noticeMapper.update(notice);
    }

    public void delete(Integer id) {
        getById(id);
        noticeMapper.deleteById(id);
    }
}
