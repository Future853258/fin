package com.example.fin.dto;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.math.BigDecimal;

//用来记录一段时间范围内的收入、支出、结余和笔数等统计数据
@Data
public class MonthlyStatsVO {

    //JsonSerialize 用于将 BigDecimal 强行转换为字符串，避免精度丢失
    /** 总收入 */
    @JsonSerialize(using = ToStringSerializer.class)
    private BigDecimal income;

    /** 总支出 */
    @JsonSerialize(using = ToStringSerializer.class)
    private BigDecimal expense;


    /** 结余 */
    /** 不是 SQL 查出来的，Service 里算：income - expense */
    @JsonSerialize(using = ToStringSerializer.class)
    private BigDecimal balance;

    /** 收入笔数 */
    private long incomeCount;
    /** 支出笔数 */
    private long expenseCount;

    /** 转账（中性交易）合计 */
    @JsonSerialize(using = ToStringSerializer.class)
    private BigDecimal transferAmount;

    /** 转账笔数 */
    private long transferCount;
}