package com.labsafety.qa.rag.service;

import com.labsafety.qa.config.AppProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class LocalHashEmbedding {

    private static final Pattern TOKEN = Pattern.compile("[\\p{IsHan}]+|[a-zA-Z0-9_]+");
    private static final Pattern PUNCTUATION = Pattern.compile("[^\\p{IsHan}a-zA-Z0-9]+");

    private final int dimension;

    public LocalHashEmbedding(AppProperties properties) {
        this.dimension = properties.getAi().getEmbedding().getDimension();
    }

    public float[] embed(String text) {
        float[] vector = new float[dimension];
        if (text == null || text.isBlank()) {
            return vector;
        }
        String normalized = PUNCTUATION.matcher(text.toLowerCase(Locale.ROOT)).replaceAll(" ");
        Matcher matcher = TOKEN.matcher(normalized);
        while (matcher.find()) {
            String token = matcher.group();
            if (token.codePoints().allMatch(Character::isDigit)) {
                addFeature(vector, token, 0.8f);
                continue;
            }
            if (token.codePoints().allMatch(cp -> Character.UnicodeScript.of(cp) == Character.UnicodeScript.HAN)) {
                if (token.length() == 1) {
                    addFeature(vector, token, 0.3f);
                } else {
                    for (int i = 0; i < token.length(); i++) {
                        addFeature(vector, token.substring(i, i + 1), 0.25f);
                        if (i + 2 <= token.length()) {
                            addFeature(vector, token.substring(i, i + 2), 1.0f);
                        }
                        if (i + 3 <= token.length()) {
                            addFeature(vector, token.substring(i, i + 3), 1.6f);
                        }
                    }
                    if (token.length() <= 8) {
                        addFeature(vector, token, 1.2f);
                    }
                }
            } else {
                addFeature(vector, token, 1.0f);
            }
        }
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

    public List<float[]> embedBatch(List<String> texts) {
        List<float[]> result = new ArrayList<>(texts.size());
        for (String text : texts) {
            result.add(embed(text));
        }
        return result;
    }

    public String modelName() {
        return "local-hash-" + dimension;
    }

    private void addFeature(float[] vector, String feature, float weight) {
        long hash = fnv1a(feature);
        int index = (int) ((hash & Long.MAX_VALUE) % dimension);
        float sign = (hash & (1L << 62)) == 0 ? 1f : -1f;
        vector[index] += sign * weight;
    }

    private long fnv1a(String value) {
        long hash = 0xcbf29ce484222325L;
        for (int i = 0; i < value.length(); i++) {
            hash ^= value.charAt(i);
            hash *= 0x100000001b3L;
        }
        return hash;
    }
}
