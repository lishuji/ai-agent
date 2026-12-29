package com.ailab.llm;

import com.ailab.config.LlmProperties;
import com.ailab.exception.LlmException;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BailianLlmClientTest {

    private HttpServer server;
    private String responseBody;
    private String contentType;
    private BailianLlmClient client;

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/chat/completions", exchange -> {
            byte[] bytes = responseBody.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", contentType);
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        });
        server.start();
        String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort() + "/v1";
        client = new BailianLlmClient(new LlmProperties("test-key", baseUrl, "qwen-plus"));
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    @Test
    void chatParsesContentAndUsage() {
        contentType = "application/json";
        responseBody = """
                {
                  "id": "chatcmpl-1",
                  "object": "chat.completion",
                  "created": 1700000000,
                  "model": "qwen-plus",
                  "choices": [
                    {"index": 0, "message": {"role": "assistant", "content": "你好"}, "finish_reason": "stop"}
                  ],
                  "usage": {"prompt_tokens": 12, "completion_tokens": 5, "total_tokens": 17}
                }
                """;

        LlmClient.ChatResult result = client.chat(List.of(ChatMessage.user("hi")));

        assertEquals("你好", result.content());
        assertEquals(12L, result.promptTokens());
        assertEquals(5L, result.completionTokens());
    }

    @Test
    void chatThrowsWhenChoicesEmpty() {
        contentType = "application/json";
        responseBody = """
                {"id": "chatcmpl-2", "choices": [], "usage": {"prompt_tokens": 3, "completion_tokens": 0}}
                """;

        LlmException ex = assertThrows(LlmException.class,
                () -> client.chat(List.of(ChatMessage.user("hi"))));
        assertTrue(ex.getCause().getMessage().contains("choices"));
    }

    @Test
    void chatStreamConcatenatesDeltasAndUsage() {
        contentType = "text/event-stream";
        responseBody = String.join("\n\n",
                "data: {\"choices\":[{\"index\":0,\"delta\":{\"role\":\"assistant\",\"content\":\"你\"}}]}",
                "data: {\"choices\":[{\"index\":0,\"delta\":{\"content\":\"好\"},\"finish_reason\":\"stop\"}]}",
                "data: {\"choices\":[],\"usage\":{\"prompt_tokens\":12,\"completion_tokens\":5,\"total_tokens\":17}}",
                "data: [DONE]",
                "") + "\n";

        LlmClient.ChatStreamResult result = client.chatStream(List.of(ChatMessage.user("hi")));

        assertEquals("你好", result.content());
        assertEquals(12L, result.promptTokens());
        assertEquals(5L, result.completionTokens());
    }
}
