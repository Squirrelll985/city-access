package com.campus.community.service;

import com.campus.community.dto.CommentDTO;
import com.campus.community.vo.CommentVO;

import java.util.List;

public interface CommentService {
    List<CommentVO> listByPostId(Long postId);
    void create(Long postId, CommentDTO dto);
    void delete(Long id);
    List<CommentVO> myComments();
}
