package com.lab.service;

import com.lab.common.PageResult;
import com.lab.entity.Notice;

/**
 * 通知服务
 */
public interface NoticeService {

    /** 我的通知分页 */
    PageResult<Notice> page(long page, long size);

    /** 未读数量 */
    long unreadCount();

    /** 单条标记已读 */
    void read(Long id);

    /** 全部标记已读 */
    void readAll();
}
