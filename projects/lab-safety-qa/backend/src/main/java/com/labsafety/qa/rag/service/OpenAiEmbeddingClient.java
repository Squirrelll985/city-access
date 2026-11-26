package com.labsafety.qa.rag.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.labsafety.qa.config.AppProperties;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class OpenAiEmbeddingClient {

    private final AppProperties properties;
    private final RestClient restClient;

    public OpenAiEmbeddingClient(AppProperties properties) {
        this.properties = properties;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(properties.getAi().getEmbedding().getTimeoutSeconds()));
        String baseUrl = properties.getAi().getEmbedding().getBaseUrl();
        if (!baseUrl.endsWith("/")) {
            baseUrl = baseUrl + "/";
        }
        this.restClient = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
    }

    public List<float[]> embedBatch(List<String> texts) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", properties.getAi().getEmbedding().getModel());
        body.put("input", texts);
        body.put("dimensions", properties.getAi().getEmbedding().getDimension());
        body.put("encoding_format", "float");
        JsonNode response = restClient.post()
                .uri("embeddings")
                .header("Authorization", "Bearer " + properties.getAi().getEmbedding().getApiKey())
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(JsonNode.class);
        if (response == null || response.path("data").isMissingNode()) {
            throw new IllegalStateException("Embedding API returned empty response");
        }
        List<float[]> result = new ArrayList<>();
        for (JsonNode item : response.path("data")) {
            JsonNode vectorNode = item.path("embedding");
            float[] vector = new float[vectorNode.size()];
            for (int i = 0; i < vectorNode.size(); i++) {
                vector[i] = (float) vectorNode.get(i).asDouble();
            }
            result.add(vector);
        }
        if (result.size() != texts.size()) {
            throw new IllegalStateException("Embedding API returned mismatched vector count");
        }
        return result;
    }
}
