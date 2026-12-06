package com.college.share.mapper;

import com.college.share.entity.SysUser;
import org.apache.ibatis.annotations.Param;

public interface SysUserMapper {
    int insert(SysUser user);

    SysUser findByUsername(@Param("username") String username);

    SysUser findById(@Param("id") Long id);
}
