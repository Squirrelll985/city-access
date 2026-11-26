package com.readingnotes.mapper;

import com.readingnotes.entity.Comment;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface CommentMapper {

    List<Comment> selectByNote(@Param("noteId") Long noteId,
                               @Param("offset") int offset,
                               @Param("size") int size);

    long countByNote(@Param("noteId") Long noteId);

    Comment selectById(@Param("id") Long id);

    int insert(Comment comment);

    int deleteById(@Param("id") Long id);
}
