package com.example.fin.agent.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import lombok.Data;

import java.util.List;

@Data
//JSON 里有、Java 类里没有的字段，别报错，直接忽略。
@JsonIgnoreProperties(ignoreUnknown = true)
//映射
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class ChatResponse {
    private List<Choice> choices;    //模型生成的回复，通常只有一个
    private Usage usage;

    @Data
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public static class Choice {
        private ChatMessage message;
        private String finishReason; // → finish_reason
    }

    @Data
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public static class Usage {
        private int promptTokens;      // → prompt_tokens
        private int completionTokens;  // → completion_tokens
        private int totalTokens;       // → total_tokens
    }
}