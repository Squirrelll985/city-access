package com.labsafety.qa.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Data
@Component
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private Cors cors = new Cors();
    private Jwt jwt = new Jwt();
    private Security security = new Security();
    private Seed seed = new Seed();
    private Vector vector = new Vector();
    private Ai ai = new Ai();
    private Upload upload = new Upload();

    @Data
    public static class Cors {
        private List<String> allowedOrigins = new ArrayList<>();
    }

    @Data
    public static class Jwt {
        private String secret = "LabSafetyQa2026SecretKeyForHS256MustBeAtLeast32BytesLong!";
        private int adminExpireHours = 12;
        private int userExpireDays = 7;
    }

    @Data
    public static class Security {
        private boolean useRedisBlacklist = false;
        private int maxLoginFailures = 5;
        private int lockMinutes = 10;
    }

    @Data
    public static class Seed {
        private boolean enabled = true;
    }

    @Data
    public static class Vector {
        private String dir = "./data/vector-index";
        private int topK = 4;
        private int candidateFactor = 8;
        private double similarityThreshold = 0.18;
        private boolean rebuildOnStart = false;
    }

    @Data
    public static class Ai {
        private Embedding embedding = new Embedding();
        private Llm llm = new Llm();
        private WebSearch webSearch = new WebSearch();
    }

    @Data
    public static class Embedding {
        private String provider = "local";
        private String baseUrl = "https://api.openai.com/v1";
        private String apiKey = "";
        private String model = "text-embedding-3-small";
        private int dimension = 1024;
        private int timeoutSeconds = 15;
    }

    @Data
    public static class Llm {
        private String provider = "local";
        private String baseUrl = "https://api.deepseek.com/v1";
        private String apiKey = "";
        private String model = "deepseek-chat";
        private int timeoutSeconds = 60;
    }

    @Data
    public static class WebSearch {
        private String provider = "none";
        private String apiKey = "";
        private String endpoint = "https://api.tavily.com/search";
        private int maxResults = 3;
        private int timeoutSeconds = 5;
    }

    @Data
    public static class Upload {
        private String dir = "./data/uploads";
    }
}
