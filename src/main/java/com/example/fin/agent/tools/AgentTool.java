package com.example.fin.agent.tools;

import java.util.Map;

// 定义一个工具接口，所有工具都需要实现这个接口, 用来描述工具的属性和行为
public interface AgentTool {
    String name();   //工具名字
    String description();  //工具是干什么的
    Map<String, Object> parameterSchema();   //工具需要的参数
    ToolResult execute(Map<String, Object> args);   //工具执行方法，真正的调用逻辑
    /*
      args是一个纯json字符串，需要解析成map格式，使用ToolArgs类来解析
     */
}
