package com.example.fin;


import com.example.fin.agent.tools.ToolResult;
import com.example.fin.agent.trace.AgentTrace;
import com.example.fin.agent.trace.AgentTraceService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
public class AgentTraceServiceTest {
    @Autowired
    private AgentTraceService service;

    @Test
    void insertAndQuery() {
        String traceId = UUID.randomUUID().toString();

        service.log(
                traceId,
                "session-1",
                1,
                "monthlyStats",
                Map.of("type", "EXPENSE"),
                new ToolResult(
                        Map.of("expense", "20.00"),
                        "{\"expense\":\"20.00\"}",
                        1
                ),
                12,
                null,
                true,
                null
        );

        List<AgentTrace> list = service.list(traceId);

        assertEquals(1, list.size());
        assertEquals("monthlyStats", list.get(0).getToolName());
        assertTrue(list.get(0).getSuccess());
        assertTrue(list.get(0).getToolArgs().contains("EXPENSE"));
    }

}
