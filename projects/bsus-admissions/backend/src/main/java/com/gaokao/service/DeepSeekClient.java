package com.gaokao.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * DeepSeek 大模型客户端（OpenAI 兼容协议）
 * 未配置 api-key 或调用失败时由上层回退到本地检索。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DeepSeekClient {

    private final ObjectMapper objectMapper;

    @Value("${gaokao.ai.enabled:true}")
    private boolean enabled;

    @Value("${gaokao.ai.api-key:}")
    private String apiKey;

    @Value("${gaokao.ai.base-url:https://api.deepseek.com}")
    private String baseUrl;

    @Value("${gaokao.ai.model:deepseek-flash}")
    private String model;

    @Value("${gaokao.ai.timeout-seconds:40}")
    private long timeoutSeconds;

    @Value("${gaokao.ai.max-tokens:900}")
    private int maxTokens;

    private HttpClient httpClient;

    @PostConstruct
    public void init() {
        httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    public boolean isEnabled() {
        return enabled && apiKey != null && !apiKey.isBlank();
    }

    /**
     * 发起一次对话
     *
     * @param systemPrompt 系统提示词（角色、约束、参考资料）
     * @param question     用户问题
     * @return 模型回复文本
     */
    public String chat(String systemPrompt, String question) throws Exception {
        List<Map<String, String>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", systemPrompt));
        messages.add(Map.of("role", "user", "content", question));

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("model", model);
        payload.put("messages", messages);
        payload.put("temperature", 0.5);
        payload.put("max_tokens", maxTokens);
        payload.put("stream", false);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl.replaceAll("/+$", "") + "/chat/completions"))
                .timeout(Duration.ofSeconds(timeoutSeconds))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(
                        objectMapper.writeValueAsString(payload), java.nio.charset.StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> response = httpClient.send(request,
                HttpResponse.BodyHandlers.ofString(java.nio.charset.StandardCharsets.UTF_8));

        if (response.statusCode() != 200) {
            log.warn("DeepSeek 接口返回 {}: {}", response.statusCode(),
                    response.body() == null ? "" : response.body().substring(0, Math.min(200, response.body().length())));
            throw new IllegalStateException("DeepSeek 接口异常: " + response.statusCode());
        }

        JsonNode root = objectMapper.readTree(response.body());
        JsonNode content = root.path("choices").path(0).path("message").path("content");
        if (content.isMissingNode() || content.asText().isBlank()) {
            throw new IllegalStateException("DeepSeek 返回内容为空");
        }
        JsonNode usage = root.path("usage");
        log.debug("DeepSeek 调用成功, tokens: prompt={}, completion={}",
                usage.path("prompt_tokens").asInt(), usage.path("completion_tokens").asInt());
        return content.asText().trim();
    }
}
