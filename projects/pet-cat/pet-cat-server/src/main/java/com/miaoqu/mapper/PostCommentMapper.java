package com.miaoqu.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.miaoqu.entity.PostComment;
import org.apache.ibatis.annotations.Mapper;

/**
 * 动态评论数据访问接口
 */
@Mapper
public interface PostCommentMapper extends BaseMapper<PostComment> {
}
