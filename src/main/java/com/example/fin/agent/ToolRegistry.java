package com.example.fin.agent;

import com.example.fin.agent.tools.AgentTool;
import com.example.fin.agent.tools.ToolResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class ToolRegistry {

    // 当 Spring Boot 启动时，它会自动扫描全项目。
    // 只要它发现有实现类（QueryBillsTool 等）实现了 AgentTool 接口（并且加了 @Component），
    // 它就会把这些实现类的对象自动装进这个 Set 里。

    // 用 Set 是因为注入顺序不重要；真正对模型展示时在 schemas() 里按名字排序。
    private final Set<AgentTool> tools;


    /**
     * 生成 OpenAI / DeepSeek 需要的 tools schema：
     *
     * [
     *   {
     *     "type": "function",
     *     "function": {
     *       "name": "queryBills",
     *       "description": "...",
     *       "parameters": { ... JSON Schema ... }
     *     }
     *   }
     * ]
     */


    // 生成需要传给LLM的所有工具的 JSON schema
    public List<Map<String,Object>> schemas() {
        return tools.stream()
                .sorted(Comparator.comparing(AgentTool::name))  //按方法首字母排序，避免顺序一直变化
                .map(this::schemaOf)
                .toList();
    }



    public ToolResult execute(String name, Map<String,Object> args) {
        // 先判断LLM发的工具名字是否为null
        String toolName = name == null ? "" : name.trim();

        //再根据工具名字在args中查找对应的参数，如果没有找到就说明该工具不存在，抛出异常
        AgentTool tool = tools.stream()   //把工具集合放到流中
                .filter(t -> t.name().equals(toolName))   //2. 过滤：只留名字匹配的
                .findFirst()    //获取第一个匹配的工具（因为此时流上可能有1个或者没有），1个就返回，没有就走orElseThrow返回Optional
                // 去 Optional 里面把结果拿出来。如果里面有工具，就赋给左边的 tool；
                // 如果里面是空的，立刻当场引爆，抛出一个异常（IllegalArgumentException）
                .orElseThrow(() -> new IllegalArgumentException("未知工具：" + toolName));

        return tool.execute(args == null ? Map.of() : args);
    }



    // 生成每个工具的 schema（即将map转换为json格式）
    private Map<String, Object> schemaOf(AgentTool tool) {
        Map<String, Object> function = Map.of(
                "name", tool.name(),  //名字
                "description", tool.description(),  //描述
                "parameters", tool.parameterSchema()  //参数
        );

        return Map.of(
                "type", "function",
                "function", function
        );
    }


}