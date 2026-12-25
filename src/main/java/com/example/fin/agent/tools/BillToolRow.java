package com.example.fin.agent.tools;


import com.example.fin.dto.BillVO;

import java.time.format.DateTimeFormatter;

//将用来保存查询数据的BillVO转换为BillToolRow类，去除不必要的字段，方便大模型调用
public record BillToolRow(
        //只要8个核心字段
        Long id,
        String txnTime,
        String type,
        String amount,
        Long categoryId,
        String categoryName,
        String merchant,
        String product
) {

    //把 Java 里的 LocalDateTime 对象，格式化成人类和大模型都极其容易看懂的标准时间字符串
    private static final DateTimeFormatter FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public static BillToolRow from(BillVO v) {
        //商品名最多显示120个字符，超过部分直接截断，用略号表示，避免大模型调用时参数过长
        String product = v.getProduct() == null ? "" : v.getProduct();
        if (product.length() > 120) {
            product = product.substring(0, 120) + "...";
        }

        return new BillToolRow(
                v.getId(),
                v.getTxnTime() == null ? "" : v.getTxnTime().format(FMT),
                v.getType(),
                v.getAmount() == null ? "0.00" : v.getAmount().toPlainString(),
                v.getCategoryId(),
                v.getCategoryName(),
                v.getMerchant() == null ? "" : v.getMerchant(),
                product
        );
    }
}
