package com.example.fin.agent.tools;

import com.example.fin.dto.MonthlyStatsVO;
import com.example.fin.service.StatsService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
//查询指定日期范围的收入、支出、结余和笔数；不传日期则统计全部
public class MonthlyStatsTool implements AgentTool {

    private final StatsService statsService;
    private final ObjectMapper objectMapper;


    //工具名字
    @Override
    public String name() {
        return "monthlyStats";
    }

    //工具是干什么的
    @Override
    public String description() {
        return "查询指定日期范围的收入、支出、结余和笔数；不传日期则统计全部。";
    }

    //工具需要的参数格式规定
    @Override
    public Map<String, Object> parameterSchema() {
        return Map.of(
                "type", "object",
                "properties", Map.of(
                        "startDate", Map.of("type", "string", "description", "yyyy-MM-dd"),
                        "endDate", Map.of("type", "string", "description", "yyyy-MM-dd，含当天")
                ),
                "required", List.of()
        );
    }

    //工具具体执行方法，真正的调用逻辑
    @Override
    public ToolResult execute(Map<String, Object> args) {
        LocalDate start = ToolArgs.dateArg(args, "startDate");
        LocalDate end = ToolArgs.dateArg(args, "endDate");

        if (start != null && end != null && start.isAfter(end)) {
            throw new IllegalArgumentException("startDate 不能晚于 endDate");
        }

        MonthlyStatsVO stats = statsService.getMonthlyStats(start, end);
        return new ToolResult(stats, json(stats), 1);
    }

    private String json(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            return "{}";
        }
    }


}
