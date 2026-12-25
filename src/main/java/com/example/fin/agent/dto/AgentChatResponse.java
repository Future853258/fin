package com.example.fin.agent.dto;

import java.util.List;
import java.util.Map;

//返回封装前端的响应
public record AgentChatResponse(
        String traceId,   //调用链 ID，本次请求在t_agent_trace中的id
        String sessionId,   //会话ID，用来判断是否是同一个会话，在t_agent_trace中查找同一个会话的内容
        String answer,   //模型回复的内容
        List<ToolCallView> toolCalls,   //工具调用记录
        Usage usage   //模型调用的token数量
) {
    public record ToolCallView(String name, Map<String,Object> args, int rows, long elapsedMs) {}
    //name 工具调用的名称
    //args 工具调用的参数
    //rows 工具从数据库里查出来了几条数据
    //elapsedMs 工具调用耗时
    public record Usage(int promptTokens, int completionTokens) {}
    //promptTokens 输入使用的token数量
    //completionTokens 输出使用的token数量
}