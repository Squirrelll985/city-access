package hq.lastmakeup.design.springboot.mapper;

import hq.lastmakeup.design.springboot.entity.User;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 用户 Mapper，全部使用 MyBatis 注解，没有 mapper.xml。
 */
@Mapper
public interface UserMapper {

    @Select("SELECT * FROM sys_user WHERE username = #{username}")
    User findByUsername(@Param("username") String username);

    @Select("SELECT * FROM sys_user WHERE user_id = #{userId}")
    User findById(@Param("userId") Long userId);

    @Select("SELECT * FROM sys_user ORDER BY user_id")
    List<User> findAll();

    @Select("SELECT COUNT(*) FROM sys_user")
    long count();

    @Insert("INSERT INTO sys_user(username, password, salt, real_name, role, status, create_time) " +
            "VALUES(#{username}, #{password}, #{salt}, #{realName}, #{role}, #{status}, NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "userId")
    int insert(User user);

    @Update("UPDATE sys_user SET status = #{status} WHERE user_id = #{userId}")
    int updateStatus(@Param("userId") Long userId, @Param("status") Integer status);
}
