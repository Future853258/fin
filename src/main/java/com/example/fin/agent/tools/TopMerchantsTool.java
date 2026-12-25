package com.example.fin.agent.tools;

import com.example.fin.dto.MerchantStatsVO;
import com.example.fin.service.StatsService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class TopMerchantsTool implements AgentTool {

    private final StatsService statsService;
    private final ObjectMapper objectMapper;

    //工具名字
    @Override
    public String name() {
        return "topMerchants";
    }

    //工具是干什么的
    @Override
    public String description() {
        return "查询指定日期范围内支出/收入最高的商户，返回商户、金额和笔数。";
    }


    //工具需要的参数与参数描述
    @Override
    public Map<String, Object> parameterSchema() {
        return Map.of(
                "type", "object",
                "properties", Map.of(
                        "startDate", Map.of("type", "string", "description", "yyyy-MM-dd"),
                        "endDate", Map.of("type", "string", "description", "yyyy-MM-dd，含当天"),
                        "type", Map.of(
                                "type", "string",
                                "enum", List.of("EXPENSE", "INCOME"),
                                "default", "EXPENSE"
                        ),
                        "limit", Map.of("type", "integer", "default", 10, "maximum", 20)
                ),
                "required", List.of()
        );
    }


    //工具执行方法，真正的调用逻辑
    @Override
    public ToolResult execute(Map<String, Object> args) {
        LocalDate start = ToolArgs.dateArg(args, "startDate");
        LocalDate end = ToolArgs.dateArg(args, "endDate");

        if (start != null && end != null && start.isAfter(end)) {
            throw new IllegalArgumentException("startDate 不能晚于 endDate");
        }

        String type = ToolArgs.enumArg(args, "type", "EXPENSE",
                Set.of("EXPENSE", "INCOME"));
        int limit = ToolArgs.clamp(ToolArgs.intArg(args, "limit", 10), 1, 20);

        List<MerchantStatsVO> list = statsService.topMerchants(start, end, type, limit);
        return new ToolResult(list, json(list), list.size());
    }


    //map转为json字符串
    private String json(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            return "[]";
        }
    }


}
