package com.ailab.llm;

import com.ailab.config.LlmProperties;
import com.ailab.exception.LlmException;
import com.openai.client.OpenAIClient;
import com.openai.client.okhttp.OpenAIOkHttpClient;
import com.openai.core.Timeout;
import com.openai.models.chat.completions.ChatCompletion;
import com.openai.models.chat.completions.ChatCompletionCreateParams;
import com.openai.models.chat.completions.ChatCompletionMessage;
import com.openai.models.completions.CompletionUsage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.List;


public class BailianLlmClient implements LlmClient {
    private final OpenAIClient client;
    private final LlmProperties properties;

    private static final Logger log = LoggerFactory.getLogger(BailianLlmClient.class);

    public BailianLlmClient(LlmProperties properties) {
        this.properties = properties;
        this.client = OpenAIOkHttpClient.builder()
                .apiKey(properties.apiKey())
                .baseUrl(properties.baseUrl())
                .timeout(Timeout.builder()
                        .connect(Duration.ofSeconds(30))
                        .read(Duration.ofSeconds(30))
                        .write(Duration.ofSeconds(30))
                        .request(Duration.ofSeconds(30))
                        .build())
                .maxRetries(3)
                .onRetry(e -> log.warn("LLM 请求重试 attempt={}/{} reason={} delay={}",
                        e.attempt(), e.maxAttempts(), e.reason(), e.plannedDelay()))
                .build();
    }

    @Override
    public ChatResult chat(List<ChatMessage> messages) {
        ChatCompletionCreateParams.Builder builder = ChatCompletionCreateParams.builder()
                .model(properties.model());

        for (ChatMessage message : messages) {
            switch (message.role()) {
                case USER -> builder.addUserMessage(message.content());
                case ASSISTANT -> builder.addAssistantMessage(message.content());
                case SYSTEM -> builder.addSystemMessage(message.content());
            }
        }

        try {
            ChatCompletion resp = client.chat().completions().create(builder.build());
            List<ChatCompletion.Choice> choices = resp.choices().orElse(List.of());
            if (choices.isEmpty()) {
                throw new IllegalStateException("LLM 响应异常：未返回可用 choices");
            }
            ChatCompletionMessage message = choices.getFirst().message()
                    .orElseThrow(() -> new IllegalStateException("LLM 响应异常：缺少 message"));
            String answer = message.content().orElse("");
            if (answer.isBlank()) {
                throw new IllegalStateException("LLM 响应异常：返回内容为空");
            }

            long prompt = resp.usage().flatMap(CompletionUsage::promptTokens).orElse(0L);
            long completion = resp.usage().flatMap(CompletionUsage::completionTokens).orElse(0L);
            return new ChatResult(answer, prompt, completion);
        } catch (LlmException e) {
            throw e;
        } catch (Exception e) {
            throw new LlmException("调用 LLM 接口失败", e);
        }
    }
}
