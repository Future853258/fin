package com.example.fin.dto;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.math.BigDecimal;

//聚合排行榜（把相同的商户合并在一起，算个总账）

@Data
public class MerchantStatsVO {

    //商户名称
    private String merchant;

    //交易金额
    @JsonSerialize(using = ToStringSerializer.class)
    private BigDecimal amount;

    //交易次数
    private Long count;
}