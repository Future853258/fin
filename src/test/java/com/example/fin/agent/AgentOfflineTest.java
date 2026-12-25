package com.example.fin.agent;

import com.example.fin.agent.dto.AgentChatRequest;
import com.example.fin.agent.dto.ChatMessage;
import com.example.fin.agent.tools.MonthlyStatsTool;
import com.example.fin.agent.trace.AgentTraceService;
import com.example.fin.dto.MonthlyStatsVO;
import com.example.fin.service.StatsService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

// 只加载这组测试需要的组件，不启动 Web 服务，也不需要数据库和 API 密钥。
@SpringJUnitConfig({AgentService.class, FakeLlmClient.class, SessionStore.class,
        ToolRegistry.class, MonthlyStatsTool.class, AgentProperties.class, ObjectMapper.class})
@ActiveProfiles("test")
class AgentOfflineTest {
    @Autowired AgentService agent;
    @Autowired FakeLlmClient fake;
    @MockBean StatsService stats;       // 用固定统计结果代替查库。
    @MockBean AgentTraceService trace; // 避免把模拟调用写入真实日志表。

    @BeforeEach
    void prepare() {
        fake.reset();
    }

    @Test
    @DisplayName("一次提问，两次模型调用：先查月度统计，再回答")
    void monthlyStatsThenAnswer() throws Exception {
        // 1. 准备工具能查到的数据。这里的 35 元和下面的模型回答是独立设置的。
        var start = LocalDate.of(2026, 11, 1);
        var end = LocalDate.of(2026, 11, 30);
        var data = new MonthlyStatsVO();
        data.setExpense(new BigDecimal("35.00"));
        when(stats.getMonthlyStats(start, end)).thenReturn(data);

        // 2. 按照模型调用顺序排好两条回复。你可以修改第二条来模拟模型答错。
        fake.thenCallTool("call_1", "monthlyStats", """
                {"startDate":"2026-11-01","endDate":"2026-11-30"}
                """);
        fake.thenAnswer("11 月支出 35.00 元。");

        // 3. 用户只提问一次，由真实的 AgentService 控制循环。
        var request = new AgentChatRequest();
        request.setMessage("2026 年 11 月花了多少钱？");
        var response = agent.chat(request);

        // 4. 只检查最终文字无法证明查过账，还要检查查了哪个月、结果有没有传回模型。
        verify(stats).getMonthlyStats(start, end);
        assertEquals(1, response.toolCalls().size());
        assertEquals("monthlyStats", response.toolCalls().get(0).name());
        var messages = fake.lastMessages();
        ChatMessage result = messages.get(messages.size() - 1);
        assertEquals("tool", result.getRole());
        assertEquals("call_1", result.getToolCallId());
        assertEquals("35.00", new ObjectMapper().readTree(result.getContent()).get("expense").asText());
        assertEquals("11 月支出 35.00 元。", response.answer());
    }

    @Test
    @DisplayName("同一会话追问时，模型能收到上一轮的问题和回答")
    void followUpIncludesHistory() {
        fake.thenAnswer("请问是哪一年？");
        fake.thenAnswer("收到，2026 年。");
        var request = new AgentChatRequest();
        request.setMessage("11 月花了多少钱？");
        var first = agent.chat(request);

        // 沿用第一次返回的 sessionId，历史消息由真实的 SessionStore 提供。
        request.setSessionId(first.sessionId());
        request.setMessage("2026 年");
        agent.chat(request);

        var messages = fake.lastMessages();
        assertEquals("system", messages.get(0).getRole());
        assertEquals("11 月花了多少钱？", messages.get(1).getContent());
        assertEquals("请问是哪一年？", messages.get(2).getContent());
        assertEquals("2026 年", messages.get(3).getContent());
        verifyNoInteractions(stats);
    }

    @Test
    @DisplayName("没有预设回复时明确报错，不回退到真实模型")
    void emptyScriptFailsLocally() {
        var request = new AgentChatRequest();
        request.setMessage("你好");
        var error = assertThrows(IllegalStateException.class, () -> agent.chat(request));
        assertTrue(error.getMessage().contains("模拟回复已用完"));
    }
}
