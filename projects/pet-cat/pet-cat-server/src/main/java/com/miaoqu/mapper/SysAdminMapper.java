package com.miaoqu.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.miaoqu.entity.SysAdmin;
import org.apache.ibatis.annotations.Mapper;

/**
 * 管理员数据访问接口
 */
@Mapper
public interface SysAdminMapper extends BaseMapper<SysAdmin> {
}
