package com.example.fin.agent.dto;


import lombok.Data;

/**
 * 单个工具调用格式
 */



@Data
public class ToolCall {
    private String id;            // 工单号（比如 call_abc123）
    private String type;          // 固定是 "function"
    private FunctionCall function;// 具体要调哪个方法

    @Data
    public static class FunctionCall {
        private String name;      // 调用的方法名
        private String arguments; // 调用方法的参数（JSON字符串，比如 "{\"time\":\"上月\",\"type\":\"餐饮\"}"
    }
}