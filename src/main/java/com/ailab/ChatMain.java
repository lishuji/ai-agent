package com.ailab;

import com.ailab.config.LlmProperties;
import com.ailab.llm.BailianLlmClient;
import com.ailab.service.ChatService;

import java.util.Scanner;

public class ChatMain {
    public static void main(String[] args) {
        ChatService chatService = new ChatService(new BailianLlmClient(LlmProperties.fromEnv()));

        try (Scanner scanner = new Scanner(System.in)) {
            System.out.println("输入问题,reset 重置历史，exit 退出");
            label:
            while (true) {
                System.out.print("> ");
                String userInput = scanner.nextLine().trim();

                switch (userInput) {
                    case "":
                        continue;
                    case "exit":
                        break label;
                    case "reset":
                        chatService.reset();
                        continue;
                }

                var response = chatService.ask(userInput);
                System.out.printf(response.content());
                System.out.printf("  [prompt=%d completion=%d 消息数=%d]%n",
                        response.promptTokens(), response.completionTokens(), chatService.messageCount());
            }
        }
    }
}
