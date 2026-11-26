package com.labsafety.qa.rag.service;

import com.labsafety.qa.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class EmbeddingService {

    private static final Logger log = LoggerFactory.getLogger(EmbeddingService.class);

    private final AppProperties properties;
    private final LocalHashEmbedding localHashEmbedding;
    private final OpenAiEmbeddingClient openAiEmbeddingClient;

    public EmbeddingService(AppProperties properties, LocalHashEmbedding localHashEmbedding,
                            OpenAiEmbeddingClient openAiEmbeddingClient) {
        this.properties = properties;
        this.localHashEmbedding = localHashEmbedding;
        this.openAiEmbeddingClient = openAiEmbeddingClient;
    }

    public EmbeddingResult embed(String text) {
        return embedBatch(List.of(text)).get(0);
    }

    public List<EmbeddingResult> embedBatch(List<String> texts) {
        if (texts.isEmpty()) {
            return List.of();
        }
        if (cloudEnabled()) {
            try {
                List<float[]> vectors = openAiEmbeddingClient.embedBatch(texts);
                List<EmbeddingResult> results = new ArrayList<>(vectors.size());
                for (float[] vector : vectors) {
                    results.add(new EmbeddingResult(normalize(vector), properties.getAi().getEmbedding().getModel()));
                }
                return results;
            } catch (Exception ex) {
                log.warn("Cloud embedding failed, falling back to local hash embedding: {}", ex.getMessage());
            }
        }
        List<float[]> vectors = localHashEmbedding.embedBatch(texts);
        List<EmbeddingResult> results = new ArrayList<>(vectors.size());
        for (float[] vector : vectors) {
            results.add(new EmbeddingResult(vector, localHashEmbedding.modelName()));
        }
        return results;
    }

    public String currentModel() {
        return cloudEnabled() ? properties.getAi().getEmbedding().getModel() : localHashEmbedding.modelName();
    }

    public boolean usingCloud() {
        return cloudEnabled();
    }

    private boolean cloudEnabled() {
        return "openai".equalsIgnoreCase(properties.getAi().getEmbedding().getProvider())
                && properties.getAi().getEmbedding().getApiKey() != null
                && !properties.getAi().getEmbedding().getApiKey().isBlank();
    }

    private float[] normalize(float[] input) {
        int dimension = properties.getAi().getEmbedding().getDimension();
        float[] vector = new float[dimension];
        int copy = Math.min(input.length, dimension);
        System.arraycopy(input, 0, vector, 0, copy);
        double norm = 0;
        for (float value : vector) {
            norm += value * value;
        }
        if (norm > 0) {
            float scale = (float) (1.0 / Math.sqrt(norm));
            for (int i = 0; i < vector.length; i++) {
                vector[i] *= scale;
            }
        }
        return vector;
    }

    public record EmbeddingResult(float[] vector, String model) {
    }
}
