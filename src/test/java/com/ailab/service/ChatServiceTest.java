package com.ailab.service;

import com.ailab.exception.LlmException;
import com.ailab.llm.ChatMessage;
import com.ailab.llm.LlmClient;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ChatServiceTest {

    private static class StubLlmClient implements LlmClient {
        private final List<List<ChatMessage>> captured = new ArrayList<>();
        private final List<LlmClient.ChatStreamResult> results = new ArrayList<>();

        StubLlmClient thenReturn(String... answers) {
            for (String answer : answers) {
                results.add(new LlmClient.ChatStreamResult(answer, 10, 20));
            }
            return this;
        }

        @Override
        public LlmClient.ChatResult chat(List<ChatMessage> messages) {
            return new LlmClient.ChatResult("unused", 0, 0);
        }

        @Override
        public LlmClient.ChatStreamResult chatStream(List<ChatMessage> messages) {
            captured.add(List.copyOf(messages));
            if (results.isEmpty()) {
                throw new LlmException("模拟调用失败", new RuntimeException("boom"));
            }
            return results.removeFirst();
        }
    }

    @Test
    void askAppendsUserAndAssistantMessages() {
        StubLlmClient stub = new StubLlmClient().thenReturn("回答1", "回答2");
        ChatService service = new ChatService(stub);

        assertEquals(1, service.messageCount());

        assertEquals("回答1", service.ask("问题1").content());
        assertEquals(3, service.messageCount());
        assertEquals(List.of(
                ChatMessage.system("你是一个简洁的技术助手，回答不超过 200 字。"),
                ChatMessage.user("问题1")), stub.captured.get(0));

        assertEquals("回答2", service.ask("问题2").content());
        assertEquals(5, service.messageCount());
        assertEquals(List.of(
                ChatMessage.system("你是一个简洁的技术助手，回答不超过 200 字。"),
                ChatMessage.user("问题1"),
                ChatMessage.assistant("回答1"),
                ChatMessage.user("问题2")), stub.captured.get(1));
    }

    @Test
    void askRollsBackUserMessageOnLlmException() {
        StubLlmClient stub = new StubLlmClient();
        ChatService service = new ChatService(stub);

        assertThrows(LlmException.class, () -> service.ask("会失败的问题"));
        assertEquals(1, service.messageCount());
    }

    @Test
    void resetClearsHistoryButKeepsSystemPrompt() {
        StubLlmClient stub = new StubLlmClient().thenReturn("回答", "新回答");
        ChatService service = new ChatService(stub);
        service.ask("问题");
        assertEquals(3, service.messageCount());

        service.reset();
        assertEquals(1, service.messageCount());

        service.ask("新问题");
        assertEquals(ChatMessage.system("你是一个简洁的技术助手，回答不超过 200 字。"),
                stub.captured.get(1).get(0));
        assertEquals(3, service.messageCount());
    }
}
