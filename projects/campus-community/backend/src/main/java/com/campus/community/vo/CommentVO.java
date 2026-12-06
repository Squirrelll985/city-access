package com.campus.community.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class CommentVO {
    private Long id;
    private Long postId;
    private Long userId;
    private String authorName;
    private String authorAvatar;
    private Long parentId;
    private String content;
    private Integer likeCount;
    private LocalDateTime createTime;
    private List<CommentVO> replies;
}
