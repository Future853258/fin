package com.example.fin.agent.tools;


import com.example.fin.dto.CategoryStatsVO;
import com.example.fin.service.StatsService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Data;
import lombok.RequiredArgsConstructor;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Data
@RequiredArgsConstructor
//财务分析，判断每种类型的支出/收入占比、金额、笔数，返回按金额倒序的列表。（一段时间范围）
public class CategoryStatsTool implements AgentTool {


    private final StatsService statsService;
    private final ObjectMapper objectMapper;

    //工具名字
    @Override
    public String name() {
        return "categoryStats";
    }

    //工具是干什么的
    @Override
    public String description() {
        return "按支出/收入分类统计金额、笔数和占比，返回按金额倒序的列表。";
    }

    //工具需要的参数和参数格式
    @Override
    public Map<String, Object> parameterSchema() {
        return Map.of(
                "type", "object",
                "properties", Map.of(
                        "startDate", Map.of("type", "string", "description", "yyyy-MM-dd"),
                        "endDate", Map.of("type", "string", "description", "yyyy-MM-dd，含当天"),
                        "type", Map.of(
                                "type", "string",
                                "enum", List.of("EXPENSE", "INCOME"),  //一定是二者中的一个
                                "default", "EXPENSE"  //默认统计支出
                        )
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

        //获取type值，没有就默认EXPENSE，但只能是EXPENSE或INCOME中的一个
        String type = ToolArgs.enumArg(args, "type", "EXPENSE",
                Set.of("EXPENSE", "INCOME"));

        List<CategoryStatsVO> list = statsService.categoryStats(start, end, type);
        return new ToolResult(list, json(list), list.size());
    }

    private String json(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            return "[]";
        }
    }
}
