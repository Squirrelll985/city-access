package com.labsafety.qa.chat.llm;

import java.util.function.Consumer;

public interface LlmClient {

    LlmResult stream(LlmRequest request, Consumer<String> onDelta);
}
