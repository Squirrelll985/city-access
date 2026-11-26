package com.example.sims.mapper;

import com.example.sims.entity.Notice;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 通知公告 Mapper（对应 notice 表）
 */
public interface NoticeMapper {

    /** 分页查询公告 */
    List<Notice> search(@Param("keyword") String keyword,
                        @Param("status") Integer status,
                        @Param("offset") int offset,
                        @Param("limit") int limit);

    /** 统计公告总数 */
    long countSearch(@Param("keyword") String keyword, @Param("status") Integer status);

    /** 按主键查询 */
    Notice findById(@Param("id") Integer id);

    /** 查询最新公告（首页展示） */
    List<Notice> findLatest(@Param("limit") int limit);

    /** 新增公告 */
    int insert(Notice notice);

    /** 修改公告 */
    int update(Notice notice);

    /** 删除公告 */
    int deleteById(@Param("id") Integer id);

    /** 公告总数 */
    long countAll();
}
