package com.example.sims.mapper;

import com.example.sims.entity.SysUser;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 系统用户 Mapper（对应 sys_user 表）
 */
public interface SysUserMapper {

    /** 根据账号查询用户（登录时使用） */
    SysUser findByUsername(@Param("username") String username);

    /** 根据主键查询 */
    SysUser findById(@Param("id") Integer id);

    /** 分页查询账号列表 */
    List<SysUser> search(@Param("keyword") String keyword,
                         @Param("role") String role,
                         @Param("offset") int offset,
                         @Param("limit") int limit);

    /** 统计账号总数（配合分页） */
    long countSearch(@Param("keyword") String keyword, @Param("role") String role);

    /** 新增账号 */
    int insert(SysUser user);

    /** 修改密码与盐值 */
    int updatePassword(@Param("id") Integer id,
                       @Param("password") String password,
                       @Param("salt") String salt);

    /** 启用/禁用账号 */
    int updateStatus(@Param("id") Integer id, @Param("status") Integer status);

    /** 更新最近登录时间 */
    int updateLastLogin(@Param("id") Integer id, @Param("time") LocalDateTime time);

    /** 删除账号 */
    int deleteById(@Param("id") Integer id);

    /** 删除某学生绑定的账号（删除学生信息时同步清理） */
    int deleteByStudentId(@Param("studentId") Integer studentId);

    /** 账号总数 */
    long countAll();
}
