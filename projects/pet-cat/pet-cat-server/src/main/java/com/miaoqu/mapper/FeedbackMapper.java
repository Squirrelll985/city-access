package com.miaoqu.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.miaoqu.entity.Feedback;
import org.apache.ibatis.annotations.Mapper;

/**
 * 留言反馈数据访问接口
 */
@Mapper
public interface FeedbackMapper extends BaseMapper<Feedback> {
}
