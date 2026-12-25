package com.example.fin.dto;

import java.util.List;


//返回前端数据格式
public record ImportResultVO(int total, int success, int duplicate, int failed,
                             List<RowError> errors) {

    /** 失败行的行号 + 原因，前端要能显示"第 37 行：金额格式错误" */
    // 解析错误信息（单条）
    public record RowError(int rowNo, String reason) {}

    /**
     * 兼容 W1 的 4 参调用。
     * record 除了规范构造器，可以再写别的构造器，但**必须**用 this(...) 委托过去。
     * 有这一行，W1ImportTest 和 ImportServiceImpl 一个都不用改。
     */
    public ImportResultVO(int total, int success, int duplicate, int failed) {
        this(total, success, duplicate, failed, List.of());
    }
}