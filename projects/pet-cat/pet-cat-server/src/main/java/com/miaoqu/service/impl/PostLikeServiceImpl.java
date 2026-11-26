package com.miaoqu.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.miaoqu.entity.PostLike;
import com.miaoqu.mapper.PostLikeMapper;
import com.miaoqu.service.PostLikeService;
import org.springframework.stereotype.Service;

/**
 * 动态点赞业务实现类
 */
@Service
public class PostLikeServiceImpl extends ServiceImpl<PostLikeMapper, PostLike> implements PostLikeService {
}
