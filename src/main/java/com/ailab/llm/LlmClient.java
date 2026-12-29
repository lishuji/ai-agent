package com.ailab.llm;

import java.util.List;

public interface LlmClient {
    ChatResult chat(List<ChatMessage> messages);

    record ChatResult(String content, long promptTokens, long completionTokens) {
    }

    ChatStreamResult chatStream(List<ChatMessage> messages);

    record ChatStreamResult(String content, long promptTokens, long completionTokens) {
    }
}
