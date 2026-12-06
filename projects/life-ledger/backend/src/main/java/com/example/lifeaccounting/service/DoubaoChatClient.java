package com.example.lifeaccounting.service;

import com.example.lifeaccounting.config.AiProperties;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Map;

@Component
public class DoubaoChatClient {
    private final RestClient restClient;
    private final AiProperties aiProperties;

    public DoubaoChatClient(RestClient.Builder restClientBuilder, AiProperties aiProperties) {
        this.restClient = restClientBuilder.build();
        this.aiProperties = aiProperties;
    }

    public String chat(String systemPrompt, String question) {
        if (!isConfigured()) {
            throw new IllegalStateException("AI chat is not configured");
        }
        Map<String, Object> request = Map.of(
                "model", aiProperties.getModel(),
                "messages", List.of(
                        Map.of("role", "system", "content", systemPrompt),
                        Map.of("role", "user", "content", question)
                ),
                "temperature", 0.3
        );
        try {
            DoubaoChatResponse response = restClient.post()
                    .uri(aiProperties.getEndpoint())
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + aiProperties.getApiKey())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(DoubaoChatResponse.class);
            String content = extractContent(response);
            if (content == null || content.isBlank()) {
                throw new IllegalStateException("AI chat returned an empty answer");
            }
            return content.trim();
        } catch (RestClientException ex) {
            throw new IllegalStateException("AI chat request failed", ex);
        }
    }

    public boolean isConfigured() {
        return hasText(aiProperties.getApiKey()) && hasText(aiProperties.getEndpoint()) && hasText(aiProperties.getModel());
    }

    private String extractContent(DoubaoChatResponse response) {
        if (response == null || response.choices() == null || response.choices().isEmpty()) {
            return null;
        }
        DoubaoMessage message = response.choices().get(0).message();
        return message == null ? null : message.content();
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    public record DoubaoChatResponse(List<DoubaoChoice> choices) {
    }

    public record DoubaoChoice(DoubaoMessage message) {
    }

    public record DoubaoMessage(String content) {
    }
}
