package com.example.lifeaccounting.mapper;

import com.example.lifeaccounting.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface UserMapper {
    User findById(Long id);
    User findByUsername(String username);
    int insert(User user);
    int updateProfile(User user);
    int updatePassword(@Param("id") Long id, @Param("password") String password);
}
