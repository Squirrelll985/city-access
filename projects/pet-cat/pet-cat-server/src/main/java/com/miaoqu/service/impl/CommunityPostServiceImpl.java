package com.miaoqu.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.miaoqu.entity.CommunityPost;
import com.miaoqu.mapper.CommunityPostMapper;
import com.miaoqu.service.CommunityPostService;
import org.springframework.stereotype.Service;

/**
 * 社区动态业务实现类
 */
@Service
public class CommunityPostServiceImpl extends ServiceImpl<CommunityPostMapper, CommunityPost> implements CommunityPostService {
}
