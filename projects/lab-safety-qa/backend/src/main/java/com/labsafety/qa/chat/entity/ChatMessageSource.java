package com.labsafety.qa.chat.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;

@Data
@TableName("chat_message_source")
public class ChatMessageSource {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long messageId;
    private String sourceType;
    private Long docId;
    private Long chunkId;
    private String docTitle;
    private String sectionTitle;
    private String snippet;
    private BigDecimal score;
    private String url;
}
