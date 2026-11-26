package com.labsafety.qa.chat.llm;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.labsafety.qa.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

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

@Service
public class WebSearchService {

    private static final Logger log = LoggerFactory.getLogger(WebSearchService.class);
    private final AppProperties properties;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public WebSearchService(AppProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4)).build();
    }

    public boolean available() {
        return "tavily".equalsIgnoreCase(properties.getAi().getWebSearch().getProvider())
                && properties.getAi().getWebSearch().getApiKey() != null
                && !properties.getAi().getWebSearch().getApiKey().isBlank();
    }

    public List<WebResult> search(String query, int maxResults) {
        if (!available()) {
            return List.of();
        }
        try {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("api_key", properties.getAi().getWebSearch().getApiKey());
            body.put("query", query);
            body.put("search_depth", "basic");
            body.put("max_results", maxResults);
            body.put("include_answer", false);
            HttpRequest request = HttpRequest.newBuilder(URI.create(properties.getAi().getWebSearch().getEndpoint()))
                    .timeout(Duration.ofSeconds(properties.getAi().getWebSearch().getTimeoutSeconds()))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body),
                            StandardCharsets.UTF_8))
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(
                    StandardCharsets.UTF_8));
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                log.warn("Web search returned status {}: {}", response.statusCode(), response.body());
                return List.of();
            }
            JsonNode root = objectMapper.readTree(response.body());
            List<WebResult> results = new ArrayList<>();
            for (JsonNode item : root.path("results")) {
                String title = item.path("title").asText("");
                String url = item.path("url").asText("");
                String content = item.path("content").asText("");
                if (!url.isBlank()) {
                    results.add(new WebResult(title, url, content));
                }
                if (results.size() >= maxResults) {
                    break;
                }
            }
            return results;
        } catch (Exception ex) {
            log.warn("Web search failed: {}", ex.getMessage());
            return List.of();
        }
    }
}
