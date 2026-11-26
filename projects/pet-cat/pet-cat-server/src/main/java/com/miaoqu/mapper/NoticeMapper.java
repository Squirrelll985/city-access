package com.miaoqu.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.miaoqu.entity.Notice;
import org.apache.ibatis.annotations.Mapper;

/**
 * 公告数据访问接口
 */
@Mapper
public interface NoticeMapper extends BaseMapper<Notice> {
}
