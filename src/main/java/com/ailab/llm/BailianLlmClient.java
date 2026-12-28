package com.ailab.llm;

import com.ailab.config.LlmProperties;
import com.ailab.exception.LlmException;
import com.openai.client.OpenAIClient;
import com.openai.client.okhttp.OpenAIOkHttpClient;
import com.openai.models.chat.completions.ChatCompletion;
import com.openai.models.chat.completions.ChatCompletionCreateParams;
import com.openai.models.chat.completions.ChatCompletionMessage;
import com.openai.models.completions.CompletionUsage;

import java.util.List;

public class BailianLlmClient implements LlmClient {
    private final OpenAIClient client;
    private final LlmProperties properties;

    public BailianLlmClient(LlmProperties properties) {
        this.properties = properties;
        this.client = new OpenAIOkHttpClient.Builder()
                .apiKey(properties.apiKey())
                .baseUrl(properties.baseUrl())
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
