package com.labsafety.qa.chat.llm;

import com.labsafety.qa.config.AppProperties;
import org.springframework.stereotype.Service;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

@Service
public class LlmService {

    private final AppProperties properties;
    private final OpenAiLlmClient openAiLlmClient;
    private final LocalLlmClient localLlmClient;

    public LlmService(AppProperties properties, OpenAiLlmClient openAiLlmClient, LocalLlmClient localLlmClient) {
        this.properties = properties;
        this.openAiLlmClient = openAiLlmClient;
        this.localLlmClient = localLlmClient;
    }

    public LlmResult stream(LlmRequest request, Consumer<String> onDelta) {
        if (cloudEnabled()) {
            AtomicBoolean emitted = new AtomicBoolean(false);
            try {
                return openAiLlmClient.stream(request, delta -> {
                    emitted.set(true);
                    onDelta.accept(delta);
                });
            } catch (RuntimeException ex) {
                if (emitted.get()) {
                    throw ex;
                }
                return localLlmClient.stream(request, onDelta);
            }
        }
        return localLlmClient.stream(request, onDelta);
    }

    public String activeModel() {
        return cloudEnabled() ? properties.getAi().getLlm().getModel() : "local-safety-composer";
    }

    private boolean cloudEnabled() {
        return ("openai".equalsIgnoreCase(properties.getAi().getLlm().getProvider())
                || "compatible".equalsIgnoreCase(properties.getAi().getLlm().getProvider()))
                && properties.getAi().getLlm().getApiKey() != null
                && !properties.getAi().getLlm().getApiKey().isBlank();
    }
}
