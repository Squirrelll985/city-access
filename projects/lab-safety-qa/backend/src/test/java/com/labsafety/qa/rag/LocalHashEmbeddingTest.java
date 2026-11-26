package com.labsafety.qa.rag;

import com.labsafety.qa.config.AppProperties;
import com.labsafety.qa.rag.service.LocalHashEmbedding;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LocalHashEmbeddingTest {

    private final LocalHashEmbedding embedding = new LocalHashEmbedding(new AppProperties());

    @Test
    void shouldProduceNormalizedFixedDimensionVectors() {
        float[] vector = embedding.embed("乙醚应如何存放");
        assertEquals(1024, vector.length);
        double norm = 0;
        for (float value : vector) {
            norm += value * value;
        }
        assertEquals(1.0, norm, 0.001);
    }

    @Test
    void relatedTextShouldHaveHigherSimilarity() {
        float[] query = embedding.embed("乙醚储存要求");
        float[] related = embedding.embed("乙醚应储存于阴凉通风的专用易燃液体柜中，远离火源和氧化剂。");
        float[] unrelated = embedding.embed("实验室安全培训每年组织一次复训和应急演练。");
        assertTrue(cosine(query, related) > cosine(query, unrelated));
    }

    private double cosine(float[] a, float[] b) {
        double sum = 0;
        for (int i = 0; i < a.length; i++) {
            sum += a[i] * b[i];
        }
        return sum;
    }
}
