package com.example.fin.agent.trace;

import com.example.fin.agent.dto.ChatResponse;
import com.example.fin.agent.tools.ToolResult;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.security.Principal;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class AgentTraceService {


    private final AgentTraceMapper agentTraceMapper;
    private final ObjectMapper objectMapper;

    /**
     * 记录一次工具调用。
     *
     * trace 是旁路，不应该因为它失败而让用户的问题失败。
     */
    public void log(String traceId,
                    String sessionId,
                    int stepNo,
                    String toolName,
                    Map<String, Object> args,  //大模型给工具的参数,string是参数名,object是参数值
                    ToolResult result,
                    long elapsedMs,
                    ChatResponse.Usage usage,
                    boolean success,
                    String errorMsg) {

        AgentTrace t = new AgentTrace();
        t.setTraceId(traceId);
        t.setSessionId(sessionId);
        t.setStepNo(stepNo);
        t.setToolName(toolName);
        t.setToolArgs(toJson(args));
        t.setResultRows(result == null ? 0 : result.rowCount());
        t.setElapsedMs((int) elapsedMs);
        t.setPromptTokens(usage == null ? 0 : usage.getPromptTokens());
        t.setCompletionTokens(usage == null ? 0 : usage.getCompletionTokens());
        t.setSuccess(success);
        t.setErrorMsg(truncate(errorMsg, 512));

        try {
            agentTraceMapper.insert(t);
        } catch (Exception e) {
            log.warn("写 trace 失败，traceId={}，tool={}", traceId, toolName, e);
        }
    }


    /** 查询一次对话的完整调用链 */
    public List<AgentTrace> list(String traceId) {
        return agentTraceMapper.selectByTraceId(traceId);
    }



    /** 把 map 转换为 JSON 字符串（因为map不能直接写入数据库，所以要转换为字符串） */
    private String toJson(Map<String, Object> args) {
        try {
            return objectMapper.writeValueAsString(args == null ? Map.of() : args);
        } catch (Exception e) {
            return "{}";
        }
    }


    /** 截断字符串，最多 max 字符 */
    private String truncate(String s, int max) {
        if (s == null) {
            return null;
        }
        return s.length() <= max ? s : s.substring(0, max);
    }





}
