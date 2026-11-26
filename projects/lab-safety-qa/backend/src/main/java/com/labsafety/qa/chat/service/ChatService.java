package com.labsafety.qa.chat.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.labsafety.qa.chat.dto.FeedbackRequest;
import com.labsafety.qa.chat.dto.FeedbackVO;
import com.labsafety.qa.chat.dto.MessageVO;
import com.labsafety.qa.chat.dto.SessionVO;
import com.labsafety.qa.chat.dto.SourceVO;
import com.labsafety.qa.chat.entity.ChatMessage;
import com.labsafety.qa.chat.entity.ChatMessageSource;
import com.labsafety.qa.chat.entity.ChatSession;
import com.labsafety.qa.chat.entity.QaFeedback;
import com.labsafety.qa.chat.llm.LlmMessage;
import com.labsafety.qa.chat.llm.LlmRequest;
import com.labsafety.qa.chat.llm.LlmResult;
import com.labsafety.qa.chat.llm.LlmService;
import com.labsafety.qa.chat.llm.PromptFactory;
import com.labsafety.qa.chat.llm.WebResult;
import com.labsafety.qa.chat.llm.WebSearchService;
import com.labsafety.qa.chat.mapper.ChatMessageMapper;
import com.labsafety.qa.chat.mapper.ChatMessageSourceMapper;
import com.labsafety.qa.chat.mapper.ChatSessionMapper;
import com.labsafety.qa.chat.mapper.QaFeedbackMapper;
import com.labsafety.qa.common.BizException;
import com.labsafety.qa.config.AppProperties;
import com.labsafety.qa.rag.service.RetrievalService;
import jakarta.annotation.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;

@Service
public class ChatService {

    private static final Logger log = LoggerFactory.getLogger(ChatService.class);
    private final ChatSessionMapper sessionMapper;
    private final ChatMessageMapper messageMapper;
    private final ChatMessageSourceMapper sourceMapper;
    private final QaFeedbackMapper feedbackMapper;
    private final RetrievalService retrievalService;
    private final WebSearchService webSearchService;
    private final PromptFactory promptFactory;
    private final LlmService llmService;
    private final AppProperties properties;
    private final ObjectMapper objectMapper;

    @Resource(name = "chatExecutor")
    private Executor chatExecutor;

    public ChatService(ChatSessionMapper sessionMapper, ChatMessageMapper messageMapper,
                       ChatMessageSourceMapper sourceMapper, QaFeedbackMapper feedbackMapper,
                       RetrievalService retrievalService, WebSearchService webSearchService,
                       PromptFactory promptFactory, LlmService llmService,
                       AppProperties properties, ObjectMapper objectMapper) {
        this.sessionMapper = sessionMapper;
        this.messageMapper = messageMapper;
        this.sourceMapper = sourceMapper;
        this.feedbackMapper = feedbackMapper;
        this.retrievalService = retrievalService;
        this.webSearchService = webSearchService;
        this.promptFactory = promptFactory;
        this.llmService = llmService;
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    public SessionVO createSession(Long userId) {
        ChatSession session = new ChatSession();
        session.setUserId(userId);
        session.setTitle("新的对话");
        session.setLastMessage("");
        session.setMessageCount(0);
        session.setCreatedAt(LocalDateTime.now());
        session.setUpdatedAt(LocalDateTime.now());
        sessionMapper.insert(session);
        return toSessionVO(session);
    }

    public List<SessionVO> listSessions(Long userId) {
        List<ChatSession> sessions = sessionMapper.selectList(new LambdaQueryWrapper<ChatSession>()
                .eq(ChatSession::getUserId, userId)
                .orderByDesc(ChatSession::getUpdatedAt)
                .last("LIMIT 50"));
        return sessions.stream().map(this::toSessionVO).toList();
    }

    @Transactional
    public void deleteSession(Long userId, Long sessionId) {
        ChatSession session = requireSession(userId, sessionId);
        List<ChatMessage> messages = messageMapper.selectList(new LambdaQueryWrapper<ChatMessage>()
                .eq(ChatMessage::getSessionId, sessionId));
        if (!messages.isEmpty()) {
            List<Long> messageIds = messages.stream().map(ChatMessage::getId).toList();
            sourceMapper.delete(new LambdaQueryWrapper<ChatMessageSource>()
                    .in(ChatMessageSource::getMessageId, messageIds));
            feedbackMapper.delete(new LambdaQueryWrapper<QaFeedback>()
                    .in(QaFeedback::getMessageId, messageIds));
            messageMapper.delete(new LambdaQueryWrapper<ChatMessage>()
                    .eq(ChatMessage::getSessionId, sessionId));
        }
        sessionMapper.deleteById(session.getId());
    }

    public List<MessageVO> messages(Long userId, Long sessionId) {
        requireSession(userId, sessionId);
        List<ChatMessage> messages = messageMapper.selectList(new LambdaQueryWrapper<ChatMessage>()
                .eq(ChatMessage::getSessionId, sessionId)
                .orderByAsc(ChatMessage::getId));
        Map<Long, List<SourceVO>> sources = loadSources(messages);
        Map<Long, FeedbackVO> feedback = loadFeedback(userId, messages);
        List<MessageVO> result = new ArrayList<>();
        for (ChatMessage message : messages) {
            result.add(new MessageVO(message.getId(), message.getRoleCode(), message.getContentText(),
                    message.getModelName(), message.getLatencyMs(), message.getCreatedAt(),
                    sources.getOrDefault(message.getId(), List.of()),
                    feedback.get(message.getId())));
        }
        return result;
    }

    public SseEmitter ask(Long userId, Long sessionId, String question, SseEmitter emitter) {
        ChatSession session = requireSession(userId, sessionId);
        String trimmed = question.trim();
        ChatMessage userMessage = new ChatMessage();
        userMessage.setSessionId(sessionId);
        userMessage.setRoleCode("USER");
        userMessage.setContentText(trimmed);
        userMessage.setCreatedAt(LocalDateTime.now());
        messageMapper.insert(userMessage);

        if (session.getMessageCount() == null || session.getMessageCount() == 0) {
            session.setTitle(truncate(trimmed, 20));
        }
        session.setLastMessage(truncate(trimmed, 120));
        session.setMessageCount((session.getMessageCount() == null ? 0 : session.getMessageCount()) + 1);
        session.setUpdatedAt(LocalDateTime.now());
        sessionMapper.updateById(session);

        List<LlmMessage> history = loadHistory(sessionId, userMessage.getId());
        send(emitter, "meta", Map.of(
                "sessionId", sessionId,
                "userMessageId", userMessage.getId(),
                "title", session.getTitle(),
                "createdAt", userMessage.getCreatedAt()
        ));
        chatExecutor.execute(() -> generateAnswer(userId, session, userMessage, history, emitter));
        return emitter;
    }

    private void generateAnswer(Long userId, ChatSession session, ChatMessage userMessage,
                                List<LlmMessage> history, SseEmitter emitter) {
        long start = System.currentTimeMillis();
        StringBuilder answer = new StringBuilder();
        try {
            RetrievalService.RetrievalResult retrieval = retrievalService.retrieve(userMessage.getContentText(),
                    properties.getVector().getTopK());
            List<RetrievalService.RetrievedChunk> sources = retrieval.chunks();
            boolean needWeb = sources.isEmpty()
                    || retrieval.topScore() < properties.getVector().getSimilarityThreshold();
            List<WebResult> webResults = List.of();
            if (needWeb && webSearchService.available()) {
                webResults = webSearchService.search(userMessage.getContentText(),
                        properties.getAi().getWebSearch().getMaxResults());
            }
            LlmRequest llmRequest = new LlmRequest(promptFactory.systemPrompt(), history,
                    userMessage.getContentText(), "", sources, webResults);
            String context = promptFactory.context(llmRequest);
            llmRequest = new LlmRequest(llmRequest.systemPrompt(), history, llmRequest.question(),
                    context, sources, webResults);

            LlmResult result = llmService.stream(llmRequest, delta -> {
                answer.append(delta);
                send(emitter, "delta", Map.of("content", delta));
            });
            String finalContent = result.content() == null || result.content().isBlank()
                    ? answer.toString() : result.content();
            ChatMessage assistant = saveAssistant(session, finalContent, result.model(),
                    System.currentTimeMillis() - start, sources, webResults);
            List<SourceVO> sourceVOs = loadSources(List.of(assistant)).getOrDefault(assistant.getId(), List.of());
            send(emitter, "sources", Map.of("messageId", assistant.getId(), "sources", sourceVOs));
            send(emitter, "done", Map.of(
                    "messageId", assistant.getId(),
                    "sessionId", session.getId(),
                    "model", assistant.getModelName(),
                    "latencyMs", assistant.getLatencyMs(),
                    "title", session.getTitle(),
                    "createdAt", assistant.getCreatedAt()
            ));
            emitter.complete();
        } catch (Exception ex) {
            log.error("Chat generation failed, sessionId={}", session.getId(), ex);
            try {
                send(emitter, "error", Map.of("message", "回答生成失败，请稍后重试",
                        "detail", ex.getMessage() == null ? "" : ex.getMessage()));
            } finally {
                emitter.complete();
            }
        }
    }

    private ChatMessage saveAssistant(ChatSession session, String content, String model, long latency,
                                      List<RetrievalService.RetrievedChunk> sources, List<WebResult> webResults) {
        ChatMessage assistant = new ChatMessage();
        assistant.setSessionId(session.getId());
        assistant.setRoleCode("ASSISTANT");
        assistant.setContentText(content);
        assistant.setModelName(model);
        assistant.setLatencyMs(latency);
        assistant.setCreatedAt(LocalDateTime.now());
        messageMapper.insert(assistant);
        int sourceCount = 0;
        for (RetrievalService.RetrievedChunk source : sources) {
            ChatMessageSource entity = new ChatMessageSource();
            entity.setMessageId(assistant.getId());
            entity.setSourceType("DOC");
            entity.setDocId(source.docId());
            entity.setChunkId(source.chunkId());
            entity.setDocTitle(source.docTitle());
            entity.setSectionTitle(source.sectionTitle());
            entity.setSnippet(truncate(source.content(), 200));
            entity.setScore(BigDecimal.valueOf(source.score()));
            sourceMapper.insert(entity);
            sourceCount++;
        }
        for (WebResult result : webResults) {
            ChatMessageSource entity = new ChatMessageSource();
            entity.setMessageId(assistant.getId());
            entity.setSourceType("WEB");
            entity.setDocTitle(result.title());
            entity.setSnippet(truncate(result.snippet(), 200));
            entity.setUrl(result.url());
            entity.setScore(BigDecimal.ZERO);
            sourceMapper.insert(entity);
            sourceCount++;
        }
        ChatMessage update = new ChatMessage();
        update.setId(assistant.getId());
        update.setContentText(content);
        update.setModelName(model);
        update.setLatencyMs(latency);
        messageMapper.updateById(update);
        session.setMessageCount((session.getMessageCount() == null ? 0 : session.getMessageCount()) + 1);
        session.setLastMessage(truncate(content, 120));
        session.setUpdatedAt(LocalDateTime.now());
        sessionMapper.updateById(session);
        log.debug("Saved assistant message {}, sources={}", assistant.getId(), sourceCount);
        return assistant;
    }

    @Transactional
    public FeedbackVO feedback(Long userId, FeedbackRequest request) {
        if (request.getMessageId() == null) {
            throw BizException.badRequest("缺少消息编号");
        }
        ChatMessage message = messageMapper.selectById(request.getMessageId());
        if (message == null || !"ASSISTANT".equals(message.getRoleCode())) {
            throw BizException.notFound("回答不存在");
        }
        ChatSession session = requireSession(userId, message.getSessionId());
        QaFeedback feedback = feedbackMapper.selectOne(new LambdaQueryWrapper<QaFeedback>()
                .eq(QaFeedback::getMessageId, message.getId())
                .eq(QaFeedback::getUserId, userId));
        if (feedback == null) {
            feedback = new QaFeedback();
            feedback.setMessageId(message.getId());
            feedback.setUserId(userId);
            feedback.setCreatedAt(LocalDateTime.now());
        }
        feedback.setRating(request.getRating());
        feedback.setReason(request.getReason());
        feedback.setCommentText(request.getComment());
        if (feedback.getId() == null) {
            feedbackMapper.insert(feedback);
        } else {
            feedbackMapper.updateById(feedback);
        }
        return new FeedbackVO(feedback.getId(), feedback.getRating(), feedback.getReason(), feedback.getCommentText());
    }

    private List<LlmMessage> loadHistory(Long sessionId, Long excludeMessageId) {
        List<ChatMessage> messages = messageMapper.selectList(new LambdaQueryWrapper<ChatMessage>()
                .eq(ChatMessage::getSessionId, sessionId)
                .lt(ChatMessage::getId, excludeMessageId)
                .orderByDesc(ChatMessage::getId)
                .last("LIMIT 20"));
        Collections.reverse(messages);
        List<LlmMessage> history = new ArrayList<>();
        for (ChatMessage message : messages) {
            String role = "USER".equals(message.getRoleCode()) ? "user" : "assistant";
            history.add(new LlmMessage(role, truncate(message.getContentText(), 500)));
        }
        return history;
    }

    private Map<Long, List<SourceVO>> loadSources(List<ChatMessage> messages) {
        List<Long> ids = messages.stream().filter(message -> "ASSISTANT".equals(message.getRoleCode()))
                .map(ChatMessage::getId).toList();
        if (ids.isEmpty()) {
            return Map.of();
        }
        List<ChatMessageSource> sources = sourceMapper.selectList(new LambdaQueryWrapper<ChatMessageSource>()
                .in(ChatMessageSource::getMessageId, ids)
                .orderByAsc(ChatMessageSource::getId));
        Map<Long, List<SourceVO>> map = new HashMap<>();
        for (ChatMessageSource source : sources) {
            SourceVO vo = new SourceVO(source.getId(), source.getSourceType(), source.getDocId(),
                    source.getChunkId(), source.getDocTitle(), source.getSectionTitle(), source.getSnippet(),
                    source.getScore() == null ? 0 : source.getScore().doubleValue(), source.getUrl());
            map.computeIfAbsent(source.getMessageId(), key -> new ArrayList<>()).add(vo);
        }
        return map;
    }

    private Map<Long, FeedbackVO> loadFeedback(Long userId, List<ChatMessage> messages) {
        List<Long> ids = messages.stream().filter(message -> "ASSISTANT".equals(message.getRoleCode()))
                .map(ChatMessage::getId).toList();
        if (ids.isEmpty()) {
            return Map.of();
        }
        List<QaFeedback> feedbacks = feedbackMapper.selectList(new LambdaQueryWrapper<QaFeedback>()
                .eq(QaFeedback::getUserId, userId)
                .in(QaFeedback::getMessageId, ids));
        Map<Long, FeedbackVO> map = new HashMap<>();
        for (QaFeedback feedback : feedbacks) {
            map.put(feedback.getMessageId(), new FeedbackVO(feedback.getId(), feedback.getRating(),
                    feedback.getReason(), feedback.getCommentText()));
        }
        return map;
    }

    private ChatSession requireSession(Long userId, Long sessionId) {
        ChatSession session = sessionMapper.selectById(sessionId);
        if (session == null || !session.getUserId().equals(userId)) {
            throw BizException.notFound("会话不存在");
        }
        return session;
    }

    private SessionVO toSessionVO(ChatSession session) {
        return new SessionVO(session.getId(), session.getTitle(), session.getLastMessage(),
                session.getMessageCount(), session.getCreatedAt(), session.getUpdatedAt());
    }

    private void send(SseEmitter emitter, String event, Object data) {
        try {
            emitter.send(SseEmitter.event()
                    .name(event)
                    .data(objectMapper.writeValueAsString(data)));
        } catch (Exception ex) {
            log.debug("SSE client disconnected: {}", ex.getMessage());
        }
    }

    private String truncate(String value, int max) {
        if (value == null) {
            return "";
        }
        String text = value.replaceAll("\\s+", " ").trim();
        return text.length() <= max ? text : text.substring(0, max) + "...";
    }
}
