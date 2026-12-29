package com.ailab.service;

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
        // TODO 1: 把 question 加进 history
        // TODO 2: 调 llm.chat(history)
        // TODO 3: 把回复以 ASSISTANT 角色加进 history
        // TODO 4: 返回结果
        try {
            this.history.add(ChatMessage.user(question));
            LlmClient.ChatResult result = llmClient.chat(history);
            this.history.add(ChatMessage.assistant(result.content()));
            return new LlmClient.ChatResult(result.content(), result.promptTokens(), result.completionTokens());
        } catch (Exception e) {
            throw new UnsupportedOperationException(e.getMessage());
        }
    }

    /**
     * 清空历史，但保留 system prompt —— 想想为什么不能直接 clear()
     */
    public void reset() {
        // TODO
        this.history.clear();
        this.history.add(ChatMessage.system(SYSTEM_PROMPT));
    }

    public int messageCount() {
        return history.size();
    }
}
