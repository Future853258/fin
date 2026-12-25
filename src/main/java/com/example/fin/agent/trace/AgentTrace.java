package com.example.fin.agent.trace;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

//对应数据库中的t_agent_trace表
@Data
@AllArgsConstructor
@NoArgsConstructor
public class AgentTrace {
    /** 主键id */
    private Long id;

    /** 一次对话的追踪 id，UUID，了一次具体的提问（会话），一次会话可能包含多个步骤。也就有多个traceId。 */
    //用traceId来查执行报错
    private String traceId;

    /** 前端会话 id，同一会话下的所有记录 sessionId 相同 ，由前端发送过来*/
    //用sessionId来记忆会话的上下文
    private String sessionId;

    /** 第几步（1..maxSteps） */
    private Integer stepNo;

    /** 工具名，例如 monthlyStats */
    private String toolName;

    /** 工具参数 JSON 字符串 */
    private String toolArgs;

    /** 工具返回行数 */
    private Integer resultRows;

    /** 工具耗时，毫秒 */
    private Integer elapsedMs;

    /** LLM prompt(输入) tokens */
    private Integer promptTokens;

    /** LLM completion(输出) tokens */
    private Integer completionTokens;

    /** 1=成功，0=失败 */
    private Boolean success;

    /** 失败原因，最多 512 字符 */
    private String errorMsg;



}
