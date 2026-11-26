package com.labsafety.qa.chat.llm;

import com.labsafety.qa.rag.service.RetrievalService;

import java.util.List;

public record LlmRequest(String systemPrompt, List<LlmMessage> history, String question,
                         String context, List<RetrievalService.RetrievedChunk> sources,
                         List<WebResult> webResults) {
}
