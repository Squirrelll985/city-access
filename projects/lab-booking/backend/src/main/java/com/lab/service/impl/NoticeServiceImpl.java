package com.lab.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lab.common.BizException;
import com.lab.common.PageResult;
import com.lab.entity.Notice;
import com.lab.mapper.NoticeMapper;
import com.lab.security.UserContext;
import com.lab.service.NoticeService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 通知实现
 */
@Service
@RequiredArgsConstructor
public class NoticeServiceImpl implements NoticeService {

    private final NoticeMapper noticeMapper;

    @Override
    public PageResult<Notice> page(long page, long size) {
        Long userId = UserContext.requireUserId();
        long current = Math.max(page, 1);
        long pageSize = Math.min(Math.max(size, 1), 100);
        Page<Notice> p = new Page<>(current, pageSize);
        Page<Notice> result = noticeMapper.selectPage(p, new LambdaQueryWrapper<Notice>()
                .eq(Notice::getUserId, userId)
                .orderByDesc(Notice::getCreateTime)
                .orderByDesc(Notice::getId));
        return PageResult.of(result);
    }

    @Override
    public long unreadCount() {
        Long userId = UserContext.requireUserId();
        Long count = noticeMapper.selectCount(new LambdaQueryWrapper<Notice>()
                .eq(Notice::getUserId, userId)
                .eq(Notice::getIsRead, 0));
        return count == null ? 0L : count;
    }

    @Override
    public void read(Long id) {
        Long userId = UserContext.requireUserId();
        Notice notice = noticeMapper.selectById(id);
        if (notice == null) {
            throw new BizException("通知不存在");
        }
        if (!notice.getUserId().equals(userId)) {
            throw new BizException(403, "无权限操作他人的通知");
        }
        if (notice.getIsRead() != null && notice.getIsRead() == 1) {
            return;
        }
        Notice update = new Notice();
        update.setId(id);
        update.setIsRead(1);
        noticeMapper.updateById(update);
    }

    @Override
    public void readAll() {
        Long userId = UserContext.requireUserId();
        LambdaUpdateWrapper<Notice> wrapper = new LambdaUpdateWrapper<Notice>()
                .eq(Notice::getUserId, userId)
                .eq(Notice::getIsRead, 0)
                .set(Notice::getIsRead, 1);
        noticeMapper.update(null, wrapper);
    }
}
