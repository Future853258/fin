package com.example.fin.dto;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import java.math.BigDecimal;

@Data
public class CategoryStatsVO {
    /** 分类ID（数据库 t_category 表里的主键 ID） */
    private Long categoryId;
    /** 分类名称（数据库 t_category 表里的 name 字段） */
    private String categoryName;

    // 金额转字符串，防止前端精度丢失
    //当你把数据返回给前端的时候强转为字符串，前端再根据字符串进行解析
    @JsonSerialize(using = ToStringSerializer.class)
    /** 金额总和 */
    private BigDecimal amount;
    /** 交易账单数量 */
    private Long count;

    // 占比，保留4位小数（如 0.8523）
    /** 占百分比 */
    // Jackson（JSON 转换器）会直接把 BigDecimal 当作普通数字输出，保留 4位小数
    /** 占比，展示用。各行独立四舍五入到 4 位，累加不保证等于 1；前端画图请用 amount */
    private BigDecimal ratio;
}