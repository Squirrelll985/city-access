package com.example.cloudmall.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.cloudmall.entity.User;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;

public interface UserMapper extends BaseMapper<User> {

    @Select("select count(*) from sys_user where create_time >= #{start}")
    long countCreatedSince(@Param("start") LocalDateTime start);
}
