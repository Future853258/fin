package com.example.fin.agent.tools;

import com.example.fin.common.PageResult;
import com.example.fin.dto.BillQueryDTO;
import com.example.fin.dto.BillVO;
import com.example.fin.service.BillServce;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class UncategorizedTool implements AgentTool {

    private final BillServce billServce;
    private final ObjectMapper objectMapper;

    //工具名字
    @Override
    public String name() {
        return "listUncategorized";
    }

    // 工具是干什么的
    @Override
    public String description() {
        return "查询还没有分类的账单。"
                + "startDate/endDate 可选：不传就查全部旧账；传了就只查这个时间范围。"
                + "结果按交易时间倒序，返回总数和前 50 条。";
    }

    // 工具需要的参数与参数说明
    @Override
    public Map<String, Object> parameterSchema() {
        return Map.of(
                "type", "object",
                "properties", Map.of(
                        "startDate", Map.of(
                                "type", "string",
                                "description", "可选，开始日期 yyyy-MM-dd"
                        ),
                        "endDate", Map.of(
                                "type", "string",
                                "description", "可选，结束日期 yyyy-MM-dd，含当天"
                        ),
                        "type", Map.of(
                                "type", "string",
                                "enum", List.of("INCOME", "EXPENSE", "TRANSFER")
                        ),
                        "limit", Map.of(
                                "type", "integer",
                                "default", 50,
                                "maximum", 50
                        )
                ),
                // 时间不强制：不传 = 查全量旧账；传了 = 查局部
                "required", List.of()
        );
    }

    // 工具执行方法，真正的调用逻辑
    @Override
    public ToolResult execute(Map<String, Object> args) {
        int limit = ToolArgs.clamp(ToolArgs.intArg(args, "limit", 50), 1, 50);

        LocalDate start = ToolArgs.dateArg(args, "startDate");
        LocalDate end = ToolArgs.dateArg(args, "endDate");

        if (start != null && end != null && start.isAfter(end)) {
            throw new IllegalArgumentException("startDate 不能晚于 endDate");
        }

        BillQueryDTO dto = new BillQueryDTO();
        dto.setPage(1);
        dto.setSize(limit);
        dto.setCategoryId(0L);   // 0 = 未分类（数据填入表中时规定 categoryId 为 0 表示未分类）
        dto.setStartDate(start);  // null 时 SQL 不加时间条件
        dto.setEndDate(end);
        dto.setType(ToolArgs.enumArg(args, "type", null,
                Set.of("INCOME", "EXPENSE", "TRANSFER")));

        PageResult<BillVO> page = billServce.page(dto);
        List<BillToolRow> rows = page.getRows().stream()
                .map(BillToolRow::from)
                .toList();

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("total", page.getTotal());
        data.put("rows", rows);

        Map<String, Object> summary = Map.of(
                "total", page.getTotal(),
                "rows", rows.stream().limit(10).toList()
        );

        //虽然是限制了只返回前10条，但是还是给大模型返回了所有数据的总数rows.size()
        //如果用户要求要看更多数据，大模型就可以直接再发送请求（但要注意分页参数要更新，即大模型会更改对应的page页码）
        return new ToolResult(data, json(summary), rows.size());
    }

    private String json(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            return "{}";
        }
    }
}
