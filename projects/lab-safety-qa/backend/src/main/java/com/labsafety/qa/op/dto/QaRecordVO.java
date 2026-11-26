package com.labsafety.qa.op.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class QaRecordVO {

    private Long messageId;
    private Long sessionId;
    private Long userId;
    private String nickname;
    private String question;
    private String answer;
    private long sourcesCount;
    private String rating;
    private LocalDateTime createdAt;
}
