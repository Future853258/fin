package com.example.fin.agent.dto;


import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

//接受封装前端发送的请求
@Data
public class AgentChatRequest {
    @NotBlank  //不能为空
    @Size(max = 500)  //最大长度500
    private String message;   //用户消息内容

    @Size(max = 64)  //最大长度64
    private String sessionId;  //会话 ID
//    大模型没有记忆。如果用户问“这个月餐饮多少”，接着又问“那上个月呢？”，
//    你需要通过 sessionId 去数据库里查出他上一句话的聊天记录，拼在一起发给大模型。
//    如果第一次聊天，前端传 null，后端会生成一个塞回去。
}
