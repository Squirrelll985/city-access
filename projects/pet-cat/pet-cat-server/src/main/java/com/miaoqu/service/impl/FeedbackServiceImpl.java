package com.miaoqu.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.miaoqu.entity.Feedback;
import com.miaoqu.mapper.FeedbackMapper;
import com.miaoqu.service.FeedbackService;
import org.springframework.stereotype.Service;

/**
 * 留言反馈业务实现类
 */
@Service
public class FeedbackServiceImpl extends ServiceImpl<FeedbackMapper, Feedback> implements FeedbackService {
}
