package com.example.fin.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

//返回分页查询和条件查询的结果VO
@Data
public class BillVO {

    private Long id;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime txnTime;

    /** 数据库列叫 txn_type，这里叫 type，靠 SQL 的 AS 转过来 */
    private String type;

    /** 关键：BigDecimal 用 ToStringSerializer 输出成字符串 "20.00" */
    @JsonSerialize(using = ToStringSerializer.class)
    private BigDecimal amount;

    private Long categoryId;
    private String categoryName;

    private String merchant;
    private String product;
    private String paymentMethod;
    private String status;
    private String txnNo;
    private String fromAccount;
    private String toAccount;
    private String remark;
}