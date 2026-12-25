package com.example.fin.dto;

// 解析错误信息（单条）
public record ParseError(int rowNo, String reason) {}
