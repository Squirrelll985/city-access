package hq.lastmakeup.design.springboot.mapper;

import hq.lastmakeup.design.springboot.entity.SysLog;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 日志 Mapper，AOP 切面通过它把访问/操作日志写入 sys_log。
 */
@Mapper
public interface LogMapper {

    @Insert("INSERT INTO sys_log(user_id, username, log_type, module, operation, method, params, ip, result, duration, create_time) " +
            "VALUES(#{userId}, #{username}, #{logType}, #{module}, #{operation}, #{method}, #{params}, #{ip}, #{result}, #{duration}, NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "logId")
    int insert(SysLog log);

    @Select("<script>" +
            "SELECT * FROM sys_log " +
            "<where>" +
            "  <if test='keyword != null and keyword != \"\"'>" +
            "    AND (username LIKE CONCAT('%', #{keyword}, '%') " +
            "         OR operation LIKE CONCAT('%', #{keyword}, '%') " +
            "         OR module LIKE CONCAT('%', #{keyword}, '%'))" +
            "  </if>" +
            "  <if test='logType != null and logType != \"\"'> AND log_type = #{logType} </if>" +
            "</where>" +
            " ORDER BY log_id DESC" +
            "</script>")
    List<SysLog> search(@Param("keyword") String keyword, @Param("logType") String logType);

    @Select("SELECT COUNT(*) FROM sys_log")
    long count();
}
