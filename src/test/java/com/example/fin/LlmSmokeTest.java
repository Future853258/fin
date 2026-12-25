package com.example.fin;

import com.example.fin.agent.LlmClient;
import com.example.fin.agent.dto.ChatMessage;
import com.example.fin.agent.dto.ChatResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest
// 真实请求会消耗额度。仅在手动设置 RUN_LIVE_LLM_TEST=true 且有密钥时运行。
@EnabledIfEnvironmentVariable(named = "RUN_LIVE_LLM_TEST", matches = "true")
@EnabledIfEnvironmentVariable(named = "DEEPSEEK_API_KEY", matches = ".+")
class LlmSmokeTest {
    @Autowired
    LlmClient llm;

    @Test
    void ping() {
        ChatMessage sys = new ChatMessage();
        sys.setRole("system");
        sys.setContent("只回复 OK");

        ChatMessage user = new ChatMessage();
        user.setRole("user");
        user.setContent("ping");

        ChatResponse resp = llm.chat(List.of(sys, user), List.of());
        assertNotNull(resp.getChoices().get(0).getMessage().getContent());
    }
}