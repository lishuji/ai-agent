package com.ailab.config;

public record LlmProperties(String apiKey, String baseUrl, String model) {
    public static LlmProperties fromEnv() {
        String key = System.getenv("DASHSCOPE_API_KEY");
        if (key == null || key.isBlank()) {
            throw new IllegalStateException("未设置 DASHSCOPE_API_KEY 环境变量");
        }
        String base = System.getenv().getOrDefault(
                "LLM_BASE_URL", "https://dashscope.aliyuncs.com/compatible-mode/v1");
        String model = System.getenv().getOrDefault("LLM_MODEL", "qwen-plus");
        return new LlmProperties(key, base, model);
    }
}
