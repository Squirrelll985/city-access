package com.miaoqu.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.miaoqu.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;

/**
 * 前台用户数据访问接口
 */
@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {
}
