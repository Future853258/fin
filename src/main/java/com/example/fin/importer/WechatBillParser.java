package com.example.fin.importer;


import com.alibaba.excel.EasyExcel;
import com.example.fin.dto.HeaderInfo;
import com.example.fin.dto.ParseError;
import com.example.fin.dto.ParseResult;
import com.example.fin.exception.BizException;
import com.example.fin.pojo.Bill;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

// 微信账单解析器
//读取xlsx文件
@Slf4j
@Component
public class WechatBillParser {

    /** 全部已知的列名 */
    private static final Set<String> KNOWN_COLUMNS = Set.of(
            "交易时间", "交易类型", "交易对方", "商品", "收/支",
            "金额(元)", "支付方式", "当前状态", "交易单号", "商户单号", "备注");

    /** 必需列，缺一列后面就没法解析 */
    private static final List<String> REQUIRED_COLUMNS = List.of(
            "交易时间", "收/支", "金额(元)", "交易单号");

    /** 一行里命中 6 个已知列名，就认定是表头 */
    private static final int HEADER_HIT_THRESHOLD = 6;




    //获取xlsx文件所有信息
    public List<Map<Integer, String>> readAllRows(InputStream in){
        List<Map<Integer, String>> rows = EasyExcel.read(in)
                .sheet()   //默认读取第一个sheet页
                .headRowNumber(0)   //直接关闭智能识别表头，从第0行开始全部当作普通数据读取，避免丢失数据
                .doReadSync();  //同步读取，返回所有数据

        //easyexcel 读取到的数据会自动去除空格行，所以最终数据量会小于实际表中数据量
        log.info("读取到 {} 条数据", rows.size());
        return rows;
    }


    //定位获取表头行
//    定位表头 + 建列映射 + 校验必需列
//    为什么用"命中已知列名数"而不是"包含交易时间"：
//    一个单元格只有一个值，所以一行数据最多贡献 1 个精确匹配。
//    要命中 6 个，只可能是表头行。
    public HeaderInfo locateHeader(List<Map<Integer, String>> rows) {
        for (int i = 0; i < rows.size(); i++) {
            Map<String, Integer> col = buildColumnMap(rows.get(i));
            long hit = col.keySet().stream().filter(KNOWN_COLUMNS::contains).count();

            if (hit >= HEADER_HIT_THRESHOLD) {
                for (String required : REQUIRED_COLUMNS) {
                    if (!col.containsKey(required)) {
                        throw new BizException(1004, "账单缺少必要列: " + required);
                    }
                }
                log.info("表头定位成功，0 基行号={}，命中已知列 {} 个", i, hit);
                return new HeaderInfo(i, col);
            }
        }
        throw new BizException(1004, "未识别到表头，请确认是微信导出的账单");
    }




    //解析微信账单数据，封装为bill对象，返回ParseResult结果
    public ParseResult parse(List<Map<Integer, String>> rows, HeaderInfo header) {
         // 初始化成功和失败的列表
         List<Bill> ok = new ArrayList<>();
         List<ParseError> errors = new ArrayList<>();


        for (int i = header.headerRowIndex() + 1; i < rows.size(); i++) {
            Map<Integer, String> row = rows.get(i);
            // 从 1 开始，因为 Excel 里行号从 1 开始
            //确保失败是能说明是第几行失败
            int excelRow = i + 1;   // Excel 里给人看的行号

            try {
                //交易单号为空直接返回
                String txnNo = cell(row, header.columnIndex(), "交易单号");
                if (txnNo.isEmpty() || "/".equals(txnNo)) {
                    continue;       // 尾部杂行，跳过
                }


                Bill b = new Bill();
                b.setTxnTime(parseTime(cell(row, header.columnIndex(), "交易时间")));
                b.setTxnType(parseTxnType(cell(row, header.columnIndex(), "收/支")));
                b.setAmount(parseAmount(cell(row, header.columnIndex(), "金额(元)")));
                b.setMerchant(cell(row, header.columnIndex(), "交易对方"));
                b.setProduct(clean(cell(row, header.columnIndex(), "商品")));
                b.setPaymentMethod(cell(row, header.columnIndex(), "支付方式"));
                b.setStatus(cell(row, header.columnIndex(), "当前状态"));
                b.setTxnNo(txnNo);
                b.setMchNo(noneIfSlash(cell(row, header.columnIndex(), "商户单号")));
                b.setRemark(noneIfSlash(cell(row, header.columnIndex(), "备注")));
                b.setCategorySource("NONE");
                b.setUserId(1L);
                b.setDeleted(0);


                //判断中性交易的钱流向，根据支付方式判断
                fillAccounts(b, cell(row, header.columnIndex(), "交易类型"),
                        b.getPaymentMethod());

                ok.add(b);
            } catch (BizException e) {
                errors.add(new ParseError(excelRow, e.getMessage()));
            }

        }

        // 返回解析结果
        return new ParseResult(ok, errors);
    }







    //根据列名获取单元格值,取单个值
    private String cell(Map<Integer, String> row, Map<String, Integer> header, String name) {
        Integer idx = header.get(name);
        if (idx == null) {
            return "";
        }
        String v = row.get(idx);
        return v == null ? "" : v.trim();
    }




    //解析金额,把double类型（传入的是字符串）转换为BigDecimal类型
    // 有些版本带 ¥ 或千分位逗号，统一清掉
    // 保留2位小数+四舍五入
    // 校验金额是否为负数
    private BigDecimal parseAmount(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new BizException(1001, "金额为空");
        }
        // 有些版本带 ¥ 或千分位逗号，统一清掉
        String cleaned = raw.replaceAll("[¥￥,\\s]", "");
        try {
            BigDecimal v = new BigDecimal(cleaned).setScale(2, RoundingMode.HALF_UP);//保留2位小数+四舍五入
            if (v.compareTo(BigDecimal.ZERO) < 0) {
                throw new BizException(1001, "金额为负: " + raw);
            }
            return v;
        } catch (NumberFormatException e) {
            throw new BizException(1001, "金额格式错误: " + raw);
        }
    }



    //解析交易类型,把字符串转换为固定值
    // 支出：EXPENSE
    // 收入：INCOME
    // 中性交易：TRANSFER
    // 校验未知类型，抛出异常
    private String parseTxnType(String io) {
        return switch (io) {
            case "支出" -> "EXPENSE";
            case "收入" -> "INCOME";
            case "/" -> "TRANSFER";     // 中性交易：零钱充值、提现
            default -> throw new BizException(1001, "未知收/支类型: " + io);
        };
    }



    //判断/中性交易钱的流向
    private void fillAccounts(Bill bill, String txnType, String payMethod) {
        if (!"TRANSFER".equals(bill.getTxnType())) {
            return;
        }
        if ("零钱充值".equals(txnType)) {
            bill.setFromAccount(payMethod);   // 银行卡 -> 零钱
            bill.setToAccount("零钱");
        } else if ("零钱提现".equals(txnType)) {
            bill.setFromAccount("零钱");     // 零钱 -> 银行卡
            bill.setToAccount(payMethod);
        }
    }



    //定义时间格式
    private static final DateTimeFormatter TIME_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

     //解析交易时间,把字符串转换为LocalDateTime类型
    private LocalDateTime parseTime(String raw) {
        if (raw == null || raw.isBlank()) {  //判空和判断是否为空字符串
            throw new BizException(1001, "交易时间为空");
        }
        try {
            return LocalDateTime.parse(raw.trim(), TIME_FMT);
        } catch (Exception e) {
            throw new BizException(1001, "交易时间格式错误: " + raw);
        }
    }

//    商品字段里有大量连续空格，压缩成一个
    private String clean(String s) {
        if (s == null) return "";
        String t = s.replaceAll("\\s+", " ").trim();
        return t.length() > 500 ? t.substring(0, 500) : t;
    }


    // 处理商品单号中的‘/’，如果为空字符串，返回空字符串，否则返回去空格后的字符串
    private String noneIfSlash(String s) {
        return (s == null || "/".equals(s.trim())) ? "" : s.trim();
    }




    //反转列名和索引，方便根据列名获取索引
    private Map<String, Integer> buildColumnMap(Map<Integer, String> headerRow) {
        Map<String, Integer> col = new LinkedHashMap<>();
        headerRow.forEach((idx, name) -> {
            if (name != null && !name.trim().isEmpty()) {
                col.put(name.trim(), idx);  // 列名去空格后作为键，索引作为值。方便根据列名获取索引
            }
        });
        return col;
    }


}
