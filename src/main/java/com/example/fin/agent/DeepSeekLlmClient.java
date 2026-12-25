package com.example.fin.agent;

import com.example.fin.agent.dto.ChatMessage;
import com.example.fin.agent.dto.ChatRequest;
import com.example.fin.agent.dto.ChatResponse;
import com.example.fin.exception.BizException;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Conditional;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Map;


//LlmClient 实现类
//封装请求参数(请求头、请求体、响应体)
@Component
@RequiredArgsConstructor
public class DeepSeekLlmClient implements LlmClient {

    private final AgentProperties props;

    //封装发送请求的方法
    @Override
    public ChatResponse chat(List<ChatMessage> messages, List<Map<String, Object>> tools) {
        // 校验配置，检查是否配置了 API Key 和 Base URL
        //isBlank() 检查字符串是否为空或仅包含空白字符（空格、制表符、换行符等）
        if (props.getApiKey() == null || props.getApiKey().isBlank()) {
            throw new BizException(3001, "未配置 DEEPSEEK_API_KEY");
        }
        if (props.getBaseUrl() == null || props.getBaseUrl().isBlank()) {
            throw new BizException(3001, "未配置 agent.base-url");
        }

        ChatRequest req = new ChatRequest();
        req.setModel(props.getModel());
        req.setMessages(messages);
        req.setTools(tools);

        // 发送请求
        try {
            ChatResponse resp = restClient().post() //说明是“寄件”（POST），不是“取件”（GET）
                    .uri("/chat/completions")   //配置具体路径参数
                    .contentType(MediaType.APPLICATION_JSON)  //说明请求体是 JSON 格式，按 JSON 格式解析
                    .body(req)  //请求体内容
                    .retrieve()   //发送请求，把服务器返回的响应（Response）拿回来
                    .body(ChatResponse.class);  //把响应体（Response Body）转换为 ChatResponse 类型

            if (resp == null  //检查响应是否为空（或者说没有响应）
                    || resp.getChoices() == null  //检查 choices 是否为空（或者说没有返回 choices）
                    || resp.getChoices().isEmpty()) {  //有 choices 但 choices 中没有数据
                throw new BizException(3001, "模型没有返回 choices");
            }

            return resp;
        } catch (RestClientException e) {
            // 401/404/超时/解码失败都会走这里
            throw new BizException(3001, "模型调用失败：" + e.getMessage());
        }
    }

    //创建 RestClient 实例，用于发送 HTTP 请求和接收响应
    private RestClient restClient(){
        //设置超时时间
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(10_000);
        factory.setReadTimeout(props.getTimeoutSeconds() * 1000);

        return RestClient.builder()
                .baseUrl(props.getBaseUrl())
                .requestFactory(factory)
                .defaultHeader("Authorization", "Bearer " + props.getApiKey())
                .build();


    }

}
