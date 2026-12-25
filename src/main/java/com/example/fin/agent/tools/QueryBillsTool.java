package com.example.fin.agent.tools;

import com.example.fin.common.PageResult;
import com.example.fin.dto.BillQueryDTO;
import com.example.fin.dto.BillVO;
import com.example.fin.service.BillServce;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
@RequiredArgsConstructor
//查询账单明细工具（按时间、类型、分类、商户、金额区间查询）（本质上实现条件查询）
public class QueryBillsTool implements AgentTool {

    public final BillServce billServce;
    public final ObjectMapper objectMapper;

    //工具名字
    @Override
    public String name() {
        return "queryBills";
    }

    //工具是干什么的
    @Override
    public String description() {
        return "按时间、类型、分类、商户、金额区间查询账单明细，返回分页后的账单列表。";
    }

    //工具需要的参数
    @Override
    public Map<String, Object> parameterSchema() {
        return Map.of(
                "type", "object",  //规定参数必须是一个对象（这里的object是JSON Schema中的object类型，不是Java中的Object类型）
                "properties", Map.of(
                        "startDate", Map.of("type", "string", "description", "开始日期 yyyy-MM-dd"),
                        "endDate", Map.of("type", "string", "description", "结束日期 yyyy-MM-dd，含当天"),
                        "type", Map.of("type", "string", "enum", List.of("INCOME", "EXPENSE", "TRANSFER")),
                        "categoryId", Map.of("type", "integer", "description", "分类 id，0 表示未分类"),
                        "merchant", Map.of("type", "string", "description", "商户名关键词"),
                        "minAmount", Map.of("type", "number"),
                        "maxAmount", Map.of("type", "number"),
                        "page", Map.of("type", "integer", "default", 1),
                        "size", Map.of("type", "integer", "default", 20, "maximum", 50)
                ),
                "required", List.of()  //required为空就说明没有必填参数
        );
    }

    //工具具体执行方法，真正的调用逻辑
    @Override
    public ToolResult execute(Map<String, Object> args) {
        //因为这个工具是执行查询操作，所以使用BillQueryDTO（分页查询、查询条件）来接收参数
        BillQueryDTO dto = new BillQueryDTO();
        //参数的格式是一个json字符串，需要解析成map格式，使用ToolArgs类来解析
        dto.setPage(ToolArgs.clamp(ToolArgs.intArg(args, "page", 1), 1, Integer.MAX_VALUE));
        dto.setSize(ToolArgs.clamp(ToolArgs.intArg(args, "size", 20), 1, 50));
        dto.setStartDate(ToolArgs.dateArg(args, "startDate"));
        dto.setEndDate(ToolArgs.dateArg(args, "endDate"));
        dto.setType(ToolArgs.enumArg(args, "type", null,
                Set.of("INCOME", "EXPENSE", "TRANSFER")));
        dto.setCategoryId(ToolArgs.longArg(args, "categoryId"));
        dto.setMerchant(ToolArgs.str(args, "merchant"));
        dto.setMinAmount(ToolArgs.decimalArg(args, "minAmount"));
        dto.setMaxAmount(ToolArgs.decimalArg(args, "maxAmount"));

        //开始日期不能晚于结束日期
        if (dto.getStartDate() != null && dto.getEndDate() != null
                && dto.getStartDate().isAfter(dto.getEndDate())) {
            throw new IllegalArgumentException("startDate 不能晚于 endDate");
        }

        //得到查询后的数据并放到pageResult中（单条数据格式是BillVO）
        PageResult<BillVO> page = billServce.page(dto);
        List<BillToolRow> rows = page.getRows().stream()
                //调用from方法将BillVO转换为BillToolRow
                .map(BillToolRow::from)
                .toList();


        // 1. 全量数据：给前端渲染表格，用户可看所有明细
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("total", page.getTotal());
        data.put("rows", rows);


        // 2. 精简摘要：只取前10条给大模型做总结，防幻觉、省Token
        // 这里的summary是一个map，因为大模型需要的是json字符串，所以要转换为json字符串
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
