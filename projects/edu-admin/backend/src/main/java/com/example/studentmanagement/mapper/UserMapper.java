package com.example.studentmanagement.mapper;

import com.example.studentmanagement.entity.User;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface UserMapper {

    @Select("""
            SELECT id, username, password, display_name AS displayName, role, status,
                   last_login_at AS lastLoginAt, created_at AS createdAt
            FROM users WHERE username = #{username}
            """)
    User findByUsername(String username);

    @Select("""
            SELECT id, username, password, display_name AS displayName, role, status,
                   last_login_at AS lastLoginAt, created_at AS createdAt
            FROM users WHERE id = #{id}
            """)
    User findById(Long id);

    @Select("""
            SELECT id, username, password, display_name AS displayName, role, status,
                   last_login_at AS lastLoginAt, created_at AS createdAt
            FROM users ORDER BY id
            """)
    List<User> findAll();

    @Insert("""
            INSERT INTO users(username, password, display_name, role, status)
            VALUES(#{username}, #{password}, #{displayName}, #{role}, #{status})
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(User user);

    @Update("UPDATE users SET password = #{password} WHERE id = #{id}")
    int updatePassword(@Param("id") Long id, @Param("password") String password);

    @Update("UPDATE users SET display_name = #{displayName} WHERE id = #{id}")
    int updateDisplayName(@Param("id") Long id, @Param("displayName") String displayName);

    @Update("UPDATE users SET role = #{role} WHERE id = #{id}")
    int updateRole(@Param("id") Long id, @Param("role") String role);

    @Update("UPDATE users SET last_login_at = CURRENT_TIMESTAMP WHERE id = #{id}")
    int touchLogin(Long id);

    @Select("SELECT COUNT(*) FROM users")
    long countAll();
}
