package com.example.fin.agent.tools;


// 定义一个工具结果记录，用来封装工具的执行结果
//将这个结果返回给大模型
public record ToolResult(Object data, String summary, int rowCount) {}
//data是原始数据，给前端和trace记录
//summary是文字描述，给大模型LLM
//rowCount是数据行数，给trace记录
