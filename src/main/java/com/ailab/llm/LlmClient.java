package com.ailab.llm;

import java.util.List;

public interface LlmClient {
    ChatResult chatStream(List<ChatMessage> messages);

    ChatResult chat(List<ChatMessage> messages);

    record ChatResult(String content, long promptTokens, long completionTokens) {

    }

//    record ChatStreamResult(String content, long promptTokens, long completionTokens) {
//    }
}
