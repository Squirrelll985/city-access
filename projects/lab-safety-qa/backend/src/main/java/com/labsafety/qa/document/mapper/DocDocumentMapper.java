package com.labsafety.qa.document.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.labsafety.qa.document.entity.DocDocument;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface DocDocumentMapper extends BaseMapper<DocDocument> {

    @Select("SELECT * FROM doc_document WHERE category_id = #{categoryId} AND status = 'ONLINE' " +
            "ORDER BY updated_at DESC LIMIT #{limit}")
    List<DocDocument> selectTopOnlineByCategory(@Param("categoryId") Long categoryId, @Param("limit") int limit);

    @Select("SELECT * FROM doc_document WHERE status = 'ONLINE' ORDER BY updated_at DESC")
    List<DocDocument> selectAllOnline();

    @Select("SELECT * FROM doc_document WHERE status IN ('PENDING','FAILED') ORDER BY updated_at DESC")
    List<DocDocument> selectNeedSync();

    @Update("UPDATE doc_document SET view_count = view_count + 1 WHERE id = #{id}")
    int incrementView(@Param("id") Long id);

    @Select("SELECT COUNT(*) FROM doc_document WHERE created_at >= #{start} AND status <> 'DELETED'")
    long countCreatedSince(@Param("start") java.time.LocalDateTime start);

    @Select("SELECT COUNT(*) FROM doc_document WHERE status = #{status}")
    long countByStatus(@Param("status") String status);

    @Select("SELECT status, COUNT(*) AS cnt FROM doc_document GROUP BY status")
    List<java.util.Map<String, Object>> countGroupByStatus();
}
