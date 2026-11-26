package com.smv.sales.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.smv.sales.common.BizException;
import com.smv.sales.entity.Notice;
import com.smv.sales.mapper.NoticeMapper;
import com.smv.sales.service.NoticeService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 公告服务实现
 */
@Service
public class NoticeServiceImpl extends ServiceImpl<NoticeMapper, Notice> implements NoticeService {

    @Override
    public List<Notice> listPublished(int limit) {
        return this.list(Wrappers.<Notice>lambdaQuery()
                .eq(Notice::getStatus, 1)
                .orderByDesc(Notice::getPublishTime)
                .last("limit " + limit));
    }

    @Override
    public void publish(Long id) {
        Notice notice = this.getById(id);
        if (notice == null) {
            throw new BizException("公告不存在");
        }
        notice.setStatus(1);
        notice.setPublishTime(LocalDateTime.now());
        this.updateById(notice);
    }
}
