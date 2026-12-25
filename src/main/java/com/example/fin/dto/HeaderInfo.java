package com.example.fin.dto;

import java.util.Map;

/** 表头信息 */
//定义一个record数据类（相当于一个实体类），用于存储表头信息，包括表头行索引和列名到索引的映射关系
public record HeaderInfo(int headerRowIndex, Map<String, Integer> columnIndex) {}
