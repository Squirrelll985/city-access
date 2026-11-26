package com.labsafety.qa.chat.llm;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.labsafety.qa.config.AppProperties;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

@Component
public class OpenAiLlmClient implements LlmClient {

    private final AppProperties properties;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public OpenAiLlmClient(AppProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    @Override
    public LlmResult stream(LlmRequest request, Consumer<String> onDelta) {
        try {
            List<Map<String, String>> messages = new ArrayList<>();
            messages.add(Map.of("role", "system", "content", request.systemPrompt()));
            if (request.history() != null) {
                for (LlmMessage message : request.history()) {
                    messages.add(Map.of("role", message.role().toLowerCase(), "content", message.content()));
                }
            }
            String userContent = "以下是从本地知识库和联网检索中得到的资料，请严格据此回答：\n\n"
                    + request.context() + "\n\n请给出结论清晰、可执行的中文回答，并用[1][2]标注依据。";
            messages.add(Map.of("role", "user", "content", userContent));

            Map<String, Object> body = new LinkedHashMap<>();
            body.put("model", properties.getAi().getLlm().getModel());
            body.put("messages", messages);
            body.put("stream", true);
            body.put("temperature", 0.2);
            body.put("max_tokens", 1200);

            String baseUrl = properties.getAi().getLlm().getBaseUrl();
            if (!baseUrl.endsWith("/")) {
                baseUrl = baseUrl + "/";
            }
            HttpRequest httpRequest = HttpRequest.newBuilder(URI.create(baseUrl + "chat/completions"))
                    .timeout(Duration.ofSeconds(properties.getAi().getLlm().getTimeoutSeconds()))
                    .header("Authorization", "Bearer " + properties.getAi().getLlm().getApiKey())
                    .header("Content-Type", "application/json")
                    .header("Accept", "text/event-stream")
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body),
                            StandardCharsets.UTF_8))
                    .build();
            HttpResponse<InputStream> response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofInputStream());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                String error = new String(response.body().readAllBytes(), StandardCharsets.UTF_8);
                throw new IllegalStateException("LLM API error " + response.statusCode() + ": " + error);
            }
            StringBuilder full = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(response.body(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (!line.startsWith("data:")) {
                        continue;
                    }
                    String payload = line.substring(5).trim();
                    if (payload.isEmpty() || "[DONE]".equals(payload)) {
                        continue;
                    }
                    JsonNode node = objectMapper.readTree(payload);
                    JsonNode choices = node.path("choices");
                    if (!choices.isArray() || choices.isEmpty()) {
                        continue;
                    }
                    JsonNode delta = choices.get(0).path("delta").path("content");
                    if (!delta.isMissingNode() && !delta.isNull()) {
                        String text = delta.asText();
                        if (!text.isEmpty()) {
                            full.append(text);
                            onDelta.accept(text);
                        }
                    }
                }
            }
            if (full.isEmpty()) {
                throw new IllegalStateException("LLM API returned empty answer");
            }
            return new LlmResult(full.toString(), properties.getAi().getLlm().getModel());
        } catch (Exception ex) {
            throw new IllegalStateException("调用云端大模型失败：" + ex.getMessage(), ex);
        }
    }
}
