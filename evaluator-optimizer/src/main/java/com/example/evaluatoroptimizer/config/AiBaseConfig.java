package com.example.evaluatoroptimizer.config;


import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * @Author：朗朗乾坤
 * @Package：com.example.evaluatoroptimizer.config
 * @Project：SpringAiGraph
 * @name：AiBaseConfig
 * @Date：2026/6/13 12:08
 * @Filename：AiBaseConfig
 * @Description:
 * @Version: 1.0
 */

@Configuration
public class AiBaseConfig {

      @Bean
      public ChatClient chatClient(ChatClient.Builder builder){
          return builder.build();

      }


    /**
     * ✅ 手动创建 Builder（graph 依赖不会自动创建这个）
     */
    @Bean
    public ChatClient.Builder chatClientBuilder(ChatModel chatModel) {
        return ChatClient.builder(chatModel);
    }

}
