# ai-agent

基于阿里云百炼（DashScope）OpenAI 兼容模式的多轮对话 Agent，使用官方 `openai-java` SDK，支持普通调用与流式输出。

## 技术栈

- Java 21
- Maven 3
- `com.openai:openai-java` 5.12.1（OpenAIOkHttpClient）
- JUnit 5 + Maven Surefire

## 环境要求

- JDK 21（项目 `pom.xml` 中 `java.version=21`，`maven.compiler.release=21`）
- 百炼 API Key（[阿里云百炼控制台](https://bailian.console.aliyun.com/) 获取）

## 配置

通过环境变量注入，无需在代码中硬编码密钥：

| 变量 | 必填 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `DASHSCOPE_API_KEY` | 是 | — | 百炼 API Key |
| `LLM_BASE_URL` | 否 | `https://dashscope.aliyuncs.com/compatible-mode/v1` | OpenAI 兼容模式地址 |
| `LLM_MODEL` | 否 | `qwen-plus` | 模型名称 |

例如在 shell 中运行：

```bash
export DASHSCOPE_API_KEY="sk-..."
```

在 IntelliJ IDEA 中可通过 Run Configuration 的 Environment Variables 配置，或使用 EnvFile 插件加载 `.env`（`.env` 与 `.env.*` 已被 `.gitignore` 忽略，不会误提交）。

## 构建与运行

```bash
mvn compile
mvn exec:java -Dexec.mainClass=com.ailab.ChatMain
```

也可以在 IDEA 中直接运行 `com.ailab.ChatMain`。交互命令：

- 输入问题：发送并获得回复
- `reset`：清空对话历史，保留 system prompt
- `exit`：退出

`ChatService` 维护多轮对话历史（system + user + assistant），出错时回滚本轮 user 消息，保证历史不被污染。

## 测试

```bash
mvn test
```

- `ChatServiceTest`：用 stub `LlmClient` 验证历史追加、异常回滚、reset 保留 system prompt
- `BailianLlmClientTest`：用 JDK 内置 `HttpServer` 模拟 OpenAI 兼容接口，验证普通/流式响应解析与 token 统计

## 项目结构

```
src/main/java/com/ailab/
├── ChatMain.java                  # 命令行交互入口
├── config/LlmProperties.java      # 从环境变量读取配置
├── exception/LlmException.java    # LLM 调用异常
├── llm/
│   ├── LlmClient.java             # 客户端接口及 ChatResult / ChatStreamResult
│   ├── ChatMessage.java           # 消息模型（SYSTEM / USER / ASSISTANT）
│   └── BailianLlmClient.java      # 百炼 SDK 实现，含超时/重试与流式输出
└── service/ChatService.java       # 多轮对话历史管理
src/test/java/com/ailab/           # 单元测试
```

## 超时与重试

`BailianLlmClient` 通过 `OpenAIOkHttpClient.Builder` 配置：

- 超时：connect / read / write / request 均为 30 秒（单次 HTTP 调用，不含重试）
- 重试：`maxRetries(3)`，指数退避，仅对连接错误、408、409、429、5xx 重试，并通过 `onRetry` 打印告警日志

流式调用开启 `stream_options.include_usage=true` 以在最后一个 chunk 收集 token 统计；若所用模型/服务端不支持该字段，可移除该设置，不影响内容输出。

## 安全说明

- API Key 仅从环境变量读取，不得提交到仓库；`.env`、`.env.*`、`*.key`、`*.pem` 等已在 `.gitignore` 中忽略
- 若怀疑密钥泄露，请及时在百炼控制台轮换
