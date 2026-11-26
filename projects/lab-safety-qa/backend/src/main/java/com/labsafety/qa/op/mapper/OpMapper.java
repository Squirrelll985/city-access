package com.labsafety.qa.op.mapper;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.labsafety.qa.op.dto.QaRecordVO;
import com.labsafety.qa.op.dto.UserRowVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Mapper
public interface OpMapper {

    @Select("""
            <script>
            SELECT m.id AS message_id, m.session_id, s.user_id, u.nickname,
                   (SELECT q.content_text FROM chat_message q
                    WHERE q.session_id = m.session_id AND q.role_code = 'USER' AND q.id &lt; m.id
                    ORDER BY q.id DESC LIMIT 1) AS question,
                   m.content_text AS answer,
                   (SELECT COUNT(*) FROM chat_message_source src WHERE src.message_id = m.id) AS sources_count,
                   (SELECT f.rating FROM qa_feedback f WHERE f.message_id = m.id LIMIT 1) AS rating,
                   m.created_at
            FROM chat_message m
            JOIN chat_session s ON s.id = m.session_id
            JOIN sys_user u ON u.id = s.user_id
            WHERE m.role_code = 'ASSISTANT'
            <if test="start != null"> AND m.created_at &gt;= #{start} </if>
            <if test="end != null"> AND m.created_at &lt;= #{end} </if>
            <if test="keyword != null and keyword != ''">
              AND (m.content_text LIKE CONCAT('%', CONCAT(#{keyword}, '%')) OR EXISTS (
                SELECT 1 FROM chat_message q2 WHERE q2.session_id = m.session_id
                AND q2.role_code = 'USER' AND q2.id &lt; m.id
                AND q2.content_text LIKE CONCAT('%', CONCAT(#{keyword}, '%'))))
            </if>
            ORDER BY m.id DESC
            </script>
            """)
    IPage<QaRecordVO> selectQaPage(Page<QaRecordVO> page, @Param("start") LocalDateTime start,
                                   @Param("end") LocalDateTime end, @Param("keyword") String keyword);

    @Select("""
            <script>
            SELECT u.id, u.username, u.nickname, u.status, u.created_at, u.last_login_at,
                   (SELECT COUNT(*) FROM chat_session s WHERE s.user_id = u.id) AS session_count,
                   (SELECT COUNT(*) FROM chat_message m JOIN chat_session s2 ON s2.id = m.session_id
                    WHERE s2.user_id = u.id AND m.role_code = 'USER') AS question_count
            FROM sys_user u
            WHERE u.role_code = 'USER'
            <if test="keyword != null and keyword != ''">
              AND (u.nickname LIKE CONCAT('%', CONCAT(#{keyword}, '%')) OR u.username LIKE CONCAT('%', CONCAT(#{keyword}, '%')))
            </if>
            ORDER BY u.id DESC
            </script>
            """)
    IPage<UserRowVO> selectUserPage(Page<UserRowVO> page, @Param("keyword") String keyword);

    @Select("SELECT CAST(created_at AS DATE) AS qa_day, COUNT(*) AS cnt FROM chat_message " +
            "WHERE role_code = 'ASSISTANT' AND created_at >= #{start} " +
            "GROUP BY CAST(created_at AS DATE) ORDER BY qa_day")
    List<Map<String, Object>> selectDailyQa(@Param("start") LocalDateTime start);

    @Select("SELECT c.name AS name, COUNT(d.id) AS cnt FROM doc_category c " +
            "LEFT JOIN doc_document d ON d.category_id = c.id AND d.status = 'ONLINE' " +
            "WHERE c.parent_id = 0 GROUP BY c.id, c.name ORDER BY c.sort_no")
    List<Map<String, Object>> selectCategoryStats();

    @Select("SELECT u.nickname AS nickname, m.content_text AS question, m.created_at AS created_at " +
            "FROM chat_message m JOIN chat_session s ON s.id = m.session_id " +
            "JOIN sys_user u ON u.id = s.user_id WHERE m.role_code = 'USER' " +
            "ORDER BY m.id DESC LIMIT 6")
    List<Map<String, Object>> selectRecentQuestions();

    @Select("SELECT COUNT(*) FROM chat_message WHERE role_code = 'ASSISTANT' AND created_at >= #{start}")
    long countAssistantSince(@Param("start") LocalDateTime start);

    @Select("SELECT COUNT(*) FROM chat_message WHERE role_code = 'ASSISTANT'")
    long countAssistantAll();
}
