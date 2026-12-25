package com.example.fin.agent.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import lombok.Data;

import java.util.List;


/**
 * 单条聊天消息格式
 */

@Data
// 忽略空值,null就不用发，省钱
@JsonInclude(JsonInclude.Include.NON_NULL)
// 驼峰命名再转换为下划线命名，符合json规范
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class ChatMessage {
    private String role;          // 谁说的？（system 开发者 / user 用户 / assistant 助手 / tool 工具）
    private String content;       // 说了啥？
    private String toolCallId;    // 工具执行结果的 ID 绑定       //tool使用（工具执行完后要返回给LLM，此时内容在content中）
    private String name;          // 工具的名字                 //tool使用
    private List<ToolCall> toolCalls; // 模型想调用的工具列表     //assistant使用
}
