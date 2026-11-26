package com.miaoqu.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.miaoqu.entity.Notice;
import com.miaoqu.mapper.NoticeMapper;
import com.miaoqu.service.NoticeService;
import org.springframework.stereotype.Service;

/**
 * 公告业务实现类
 */
@Service
public class NoticeServiceImpl extends ServiceImpl<NoticeMapper, Notice> implements NoticeService {
}
