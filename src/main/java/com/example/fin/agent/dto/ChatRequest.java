package com.example.fin.agent.dto;


import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class ChatRequest {
    private String model;                        // 寄给哪个模型（deepseek-chat）
    private List<ChatMessage> messages;          // 箱子里装的一沓聊天记录（纸条）
    private List<Map<String, Object>> tools;     // 附带的“工具箱说明书”，包含工具名、参数名、参数类型、参数描述、功能描述等各种工具信息
    private Object toolChoice = "auto";          // 告诉模型：工具你自己决定用不用
    private double temperature = 0.2;            // 模型的回答风格：0.2比较严谨死板，1.0比较发散
}
