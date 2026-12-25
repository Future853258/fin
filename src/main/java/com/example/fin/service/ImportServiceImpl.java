package com.example.fin.service;

import com.example.fin.dto.ImportResultVO;
import com.example.fin.importer.WechatBillParser;
import com.example.fin.mapper.BillMapper;
import com.example.fin.pojo.Bill;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ImportServiceImpl implements ImportService {

    private static final Long DEFAULT_USER_ID = 1L;


    /** 每批插入条数，防止单条 SQL 过大 */
    private static final int BATCH_SIZE = 500;



    private final WechatBillParser parser;
    private final BillMapper billMapper;
    private final BillClassifier classifier;



    // 导入微信账单数据
    @Override
    public ImportResultVO importWechat(InputStream in, String fileName) {
        //获取所有账单
        var row = parser.readAllRows(in);

        //获取表头
        var header = parser.locateHeader(row);

        //解析封装
        var result = parser.parse(row, header);


        // 解析完之后，将解析错误信息转换为 ImportResultVO.RowError 格式，方便返回前端
        List<ImportResultVO.RowError> rowErrors = result.errors().stream()
                .map(e -> new ImportResultVO.RowError(e.rowNo(), e.reason()))
                .toList();


        List<Bill> bills = result.bills(); // 成功解析的账单数量
        int parseFailed = result.errors().size(); // 解析失败的账单数量
        log.info("解析完成：成功 {} 条，失败 {} 条", bills.size(), parseFailed);

        if (bills.isEmpty()) {                             // ← 没数据直接返回
            return new ImportResultVO(parseFailed, 0, 0, parseFailed, rowErrors);
        }



        //去重，判断数据库中是否存在相同的账单
        // 1. 收集所有 txnNo 到 Set（用 Set 是为了自动去除文件内部可能重复的单号）
        Set<String> nos = bills.stream()
                .map(Bill::getTxnNo)
                .filter(Objects::nonNull) // 防止有些单号为空
                .collect(Collectors.toSet());

        // 2. 调 billMapper 拿到数据库中已存在的单号集合
        // （注意：这里提示里的 1L 应该是你的 userId，代表只查当前用户的账单）
        Set<String> existing = nos.isEmpty()                 // ← 改：nos 空就不查库
                ? Set.of()
                : billMapper.selectExistingNos(DEFAULT_USER_ID, nos);

        // 3. 过滤出需要插入的账单
        List<Bill> toInsert = bills.stream()
                .filter(b -> !existing.contains(b.getTxnNo()))
                .collect(Collectors.toList());

        // 4. 计算重复条数
        int duplicate = bills.size() - toInsert.size();

        // 5. 批量插入数据
        //全重复就不用插入了，直接返回
        if (toInsert.isEmpty()) {                            // ← 全重复直接返回
            return new ImportResultVO(bills.size() + parseFailed, 0, duplicate, parseFailed, rowErrors);
        }

        //为每一条需要插入的账单打分类，根据已有的分类规则进行分类
        for (Bill bill : toInsert) {
            classifier.apply(bill);
        }

        int success = 0;
        for (int i = 0; i < toInsert.size(); i += BATCH_SIZE) {
            int end = Math.min(i + BATCH_SIZE, toInsert.size());
            try {
                success += billMapper.insertBatch(toInsert.subList(i, end));
            } catch (Exception e) {
                log.error("插入失败，第 {}~{} 条", i, end - 1, e);
            }
        }

        int insertFailed = toInsert.size() - success;
        int failed = parseFailed + insertFailed;             // ← 两个来源都算, 包含解析失败和插入失败

        return new ImportResultVO(bills.size() + parseFailed, success, duplicate, failed, rowErrors);




    }
}
