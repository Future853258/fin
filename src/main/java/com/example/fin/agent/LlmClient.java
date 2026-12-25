package com.example.fin.agent;

import com.example.fin.agent.dto.ChatMessage;
import com.example.fin.agent.dto.ChatResponse;

import java.util.List;
import java.util.Map;

/**
 * 模型客户端接口。拼接请求参数，调用模型 API，返回响应体。
 */


public interface LlmClient {
    public ChatResponse chat(List<ChatMessage> messages, List<Map<String, Object>> tools);
}
