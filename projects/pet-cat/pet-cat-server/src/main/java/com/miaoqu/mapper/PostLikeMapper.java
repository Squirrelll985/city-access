package com.miaoqu.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.miaoqu.entity.PostLike;
import org.apache.ibatis.annotations.Mapper;

/**
 * 动态点赞数据访问接口
 */
@Mapper
public interface PostLikeMapper extends BaseMapper<PostLike> {
}
