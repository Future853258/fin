package com.example.fin.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

//接受前端查询参数（分页查询、查询条件）
@Data
public class BillQueryDTO {

    /** 页码，从 1 开始 */
    private int page = 1;

    /** 每页条数，默认 20，最大 100 */
    private int size = 20;

    private LocalDate startDate;    // yyyy-MM-dd
    private LocalDate endDate;      // yyyy-MM-dd（含当天）
    private String type;            // INCOME / EXPENSE / TRANSFER，对应Bill.txnType
    private Long categoryId;
    private String merchant;
    private BigDecimal minAmount;
    private BigDecimal maxAmount;
}
