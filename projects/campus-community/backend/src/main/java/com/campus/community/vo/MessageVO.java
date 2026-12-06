package com.campus.community.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class MessageVO {
    private Long id;
    private Long senderId;
    private Long receiverId;
    private String senderName;
    private String senderAvatar;
    private String content;
    private Integer isRead;
    private Integer isTop;
    private LocalDateTime createTime;
    private Boolean isSelf;
}
