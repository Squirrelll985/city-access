package com.miaoqu.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.miaoqu.entity.PostComment;
import com.miaoqu.mapper.PostCommentMapper;
import com.miaoqu.service.PostCommentService;
import org.springframework.stereotype.Service;

/**
 * 动态评论业务实现类
 */
@Service
public class PostCommentServiceImpl extends ServiceImpl<PostCommentMapper, PostComment> implements PostCommentService {
}
