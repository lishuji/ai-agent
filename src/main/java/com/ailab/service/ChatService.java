package com.ailab.service;

import com.ailab.exception.LlmException;
import com.ailab.llm.ChatMessage;
import com.ailab.llm.LlmClient;

import java.util.ArrayList;
import java.util.List;

public class ChatService {

    private static final String SYSTEM_PROMPT = "你是一个简洁的技术助手，回答不超过 200 字。";

    private final LlmClient llmClient;

    private final List<ChatMessage> history = new ArrayList<>();

    public ChatService(LlmClient llmClient) {
        this.llmClient = llmClient;
        this.history.add(ChatMessage.system(SYSTEM_PROMPT));
    }

    public LlmClient.ChatResult ask(String question) {
        this.history.add(ChatMessage.user(question));
        try {
            LlmClient.ChatResult result = llmClient.chatStream(history);
            this.history.add(ChatMessage.assistant(result.content()));
            return result;
        } catch (LlmException e) {
            history.removeLast();
            throw e;
        }
    }

    public void reset() {
        this.history.clear();
        this.history.add(ChatMessage.system(SYSTEM_PROMPT));
    }

    public int messageCount() {
        return history.size();
    }
}
