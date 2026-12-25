package com.example.fin.dto;

import com.example.fin.pojo.Bill;

import java.util.List;

//返回解析结果，包含成功和失败的交易记录
public record ParseResult(List<Bill> bills, List<ParseError> errors) {}