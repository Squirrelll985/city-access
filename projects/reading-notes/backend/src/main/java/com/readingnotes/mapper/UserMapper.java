package com.readingnotes.mapper;

import com.readingnotes.entity.User;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

public interface UserMapper {

    @Select("SELECT * FROM `user` WHERE id = #{id}")
    User findById(Long id);

    @Select("SELECT * FROM `user` WHERE username = #{username}")
    User findByUsername(String username);

    @Insert("INSERT INTO `user` (username, password, nickname, avatar, bio) "
            + "VALUES (#{username}, #{password}, #{nickname}, #{avatar}, #{bio})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(User user);

    @Update("UPDATE `user` SET nickname = #{nickname}, avatar = #{avatar}, bio = #{bio}, "
            + "updated_at = NOW() WHERE id = #{id}")
    int updateProfile(User user);

    @Update("UPDATE `user` SET password = #{password}, updated_at = NOW() WHERE id = #{id}")
    int updatePassword(@Param("id") Long id, @Param("password") String password);
}
