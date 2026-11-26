package com.miaoqu.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.miaoqu.entity.CommunityPost;
import org.apache.ibatis.annotations.Mapper;

/**
 * 社区动态数据访问接口
 */
@Mapper
public interface CommunityPostMapper extends BaseMapper<CommunityPost> {
}
