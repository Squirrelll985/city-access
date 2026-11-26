package com.example.studentmanagement.mapper;

import com.example.studentmanagement.dto.LogQuery;
import com.example.studentmanagement.entity.OperationLog;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface OperationLogMapper {

    @Insert("""
            INSERT INTO operation_logs(username, module, action, detail, ip)
            VALUES(#{username}, #{module}, #{action}, #{detail}, #{ip})
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(OperationLog log);

    String WHERE = """
            <where>
              <if test="keyword != null and keyword != ''">
                AND (l.username LIKE CONCAT('%', #{keyword}, '%')
                  OR l.module LIKE CONCAT('%', #{keyword}, '%')
                  OR l.action LIKE CONCAT('%', #{keyword}, '%')
                  OR l.detail LIKE CONCAT('%', #{keyword}, '%'))
              </if>
              <if test="module != null and module != ''">AND l.module = #{module}</if>
              <if test="dateFrom != null">AND CAST(l.created_at AS DATE) &gt;= #{dateFrom}</if>
              <if test="dateTo != null">AND CAST(l.created_at AS DATE) &lt;= #{dateTo}</if>
            </where>
            """;

    @Select("""
            <script>
            SELECT l.id, l.username, l.module, l.action, l.detail, l.ip, l.created_at AS createdAt
            FROM operation_logs l
            """ + WHERE + """
            ORDER BY l.id DESC
            LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<OperationLog> search(LogQuery query);

    @Select("<script>SELECT COUNT(*) FROM operation_logs l " + WHERE + "</script>")
    long count(LogQuery query);

    @Select("SELECT id, username, module, action, detail, ip, created_at AS createdAt FROM operation_logs ORDER BY id DESC LIMIT #{limit}")
    List<OperationLog> recent(@Param("limit") int limit);

    @Select("SELECT DISTINCT module FROM operation_logs WHERE module IS NOT NULL ORDER BY module")
    List<String> findModules();

    @Delete("DELETE FROM operation_logs")
    int deleteAll();

    @Delete("DELETE FROM operation_logs WHERE id = #{id}")
    int deleteById(Long id);
}
