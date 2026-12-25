package com.example.fin.agent;


import com.example.fin.agent.dto.AgentChatRequest;
import com.example.fin.agent.dto.AgentChatResponse;
import com.example.fin.agent.trace.AgentTrace;
import com.example.fin.agent.trace.AgentTraceService;
import com.example.fin.common.Result;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class AgentController {
    private final AgentService agentService;
    private final AgentTraceService traceService;

    @PostMapping
    public Result<AgentChatResponse> chat(@Valid @RequestBody AgentChatRequest req) {
        return Result.success(agentService.chat(req));
    }

    @GetMapping("/traces/{traceId}")
    public Result<List<AgentTrace>> traces(@PathVariable String traceId) {
        return Result.success(traceService.list(traceId));
    }


}
