package com.example.fin.agent;

import com.example.fin.agent.dto.ChatMessage;
import com.example.fin.agent.dto.ChatResponse;
import com.example.fin.agent.dto.ToolCall;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;

/**
 * 离线模型。测试先按顺序放入回复，AgentService 每调用一次 chat 就取走一条。
 * 这个类在 src/test 下，不会打进正式应用。它不访问网络，也不会根据账单计算答案。
 */
@Component
@Profile("test")
@Primary // 测试环境中即使也注册了 DeepSeekLlmClient，注入 LlmClient 时仍优先选这个类。
public class FakeLlmClient implements LlmClient {
    private final Deque<ChatResponse> replies = new ArrayDeque<>();
    private List<ChatMessage> lastMessages = List.of();

    // 模型只发出调用请求。解析 JSON、找到工具、执行查询仍由 AgentService 负责。
    public void thenCallTool(String callId, String name, String argumentsJson) {
        ToolCall.FunctionCall function = new ToolCall.FunctionCall();
        function.setName(name);
        function.setArguments(argumentsJson);

        ToolCall call = new ToolCall();
        call.setId(callId); // 工具返回结果时也要带上这个 ID，才能与请求对应。
        call.setType("function");
        call.setFunction(function);

        ChatMessage message = new ChatMessage();
        message.setToolCalls(List.of(call));
        enqueue(message, "tool_calls");
    }

    // 没有 toolCalls 时，AgentService 会结束本轮对话，直接返回这段文字。
    public void thenAnswer(String text) {
        ChatMessage message = new ChatMessage();
        message.setContent(text);
        enqueue(message, "stop");
    }

    // 按真实客户端的返回结构封装消息，业务代码就能用同一种方式读取回复。
    private void enqueue(ChatMessage message, String finishReason) {
        message.setRole("assistant");
        ChatResponse.Choice choice = new ChatResponse.Choice();
        choice.setMessage(message);
        choice.setFinishReason(finishReason);
        ChatResponse response = new ChatResponse();
        response.setChoices(List.of(choice));
        replies.addLast(response);
    }

    @Override
    public ChatResponse chat(List<ChatMessage> messages, List<Map<String, Object>> tools) {
        // AgentService 会继续往原列表追加消息，复制列表才能看到调用这一刻的输入。
        lastMessages = List.copyOf(messages);
        if (replies.isEmpty()) {
            throw new IllegalStateException("模拟回复已用完，请检查模型调用次数或补充预设回复");
        }
        return replies.removeFirst();
    }

    public List<ChatMessage> lastMessages() {
        return lastMessages;
    }

    // Spring 可能在多个测试之间复用同一个 Bean，每个用例开始前清空上次的状态。
    public void reset() {
        replies.clear();
        lastMessages = List.of();
    }
}
