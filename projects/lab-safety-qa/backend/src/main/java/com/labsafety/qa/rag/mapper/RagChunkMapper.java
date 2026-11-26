package com.labsafety.qa.rag.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.labsafety.qa.rag.entity.RagChunk;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface RagChunkMapper extends BaseMapper<RagChunk> {

    @Select("SELECT * FROM rag_chunk WHERE doc_id = #{docId} ORDER BY chunk_index")
    List<RagChunk> selectByDocId(@Param("docId") Long docId);

    @Delete("DELETE FROM rag_chunk WHERE doc_id = #{docId}")
    int deleteByDocId(@Param("docId") Long docId);

    @Select("SELECT COUNT(*) FROM rag_chunk")
    long countAll();

    @Select("SELECT c.* FROM rag_chunk c JOIN doc_document d ON d.id = c.doc_id " +
            "WHERE d.status = 'ONLINE' ORDER BY c.id LIMIT #{limit}")
    List<RagChunk> selectOnlineChunks(@Param("limit") int limit);

    @Delete("DELETE FROM rag_chunk")
    int deleteAllChunks();
}
