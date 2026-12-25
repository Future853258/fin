package com.example.fin.pojo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class Bill {
    private Long id;
    private Long userId;
    private LocalDateTime txnTime;
    private String txnType;      // INCOME / EXPENSE / TRANSFER
    private BigDecimal amount;
    // 分类 id，根据分类规则自动设置
    private Long categoryId;
    //交易对方
    private String merchant;
    private String product;
    private String paymentMethod;
    private String status;
    //交易单号，唯一标识一次交易，不会重复
    private String txnNo;
    private String mchNo;
    private String fromAccount;
    private String toAccount;
    // 分类来源，根据分类规则自动设置
    private String categorySource;
    private Long batchId;
    private String remark;
    private Integer deleted;
}