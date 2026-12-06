package com.college.share.mapper;

import com.college.share.dto.CommentView;
import com.college.share.entity.Comment;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface CommentMapper {
    int insert(Comment c);

    List<CommentView> listViewsByPost(@Param("postId") Long postId);
}
