package com.labsafety.qa.rag.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("rag_embedding_task")
public class RagEmbeddingTask {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long docId;
    private String status;
    private Integer chunkCount;
    private String errorMessage;
    private Long durationMs;
    private LocalDateTime createdAt;
    private LocalDateTime finishedAt;
}
