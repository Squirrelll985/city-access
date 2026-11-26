package com.smv.sales.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.smv.sales.entity.Notice;

import java.util.List;

/**
 * 公告服务
 */
public interface NoticeService extends IService<Notice> {

    List<Notice> listPublished(int limit);

    void publish(Long id);
}
