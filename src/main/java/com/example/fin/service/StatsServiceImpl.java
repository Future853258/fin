package com.example.fin.service;


import com.example.fin.dto.CategoryStatsVO;
import com.example.fin.dto.MerchantStatsVO;
import com.example.fin.dto.MonthlyStatsVO;
import com.example.fin.exception.BizException;
import com.example.fin.mapper.StatsMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class StatsServiceImpl implements StatsService {

    private static final Long USER_ID = 1L;


    private final StatsMapper statsMapper;


    @Override
    public MonthlyStatsVO getMonthlyStats(LocalDate startDate, LocalDate endDate) {
        MonthlyStatsVO stats = statsMapper.monthlyStats(USER_ID, startDate, endDate);
        //BigDecimal 是一个对象（引用类型）,不允许直接对两个对象使用加减乘除操作，需要使用对应的方法
        stats.setBalance(stats.getIncome().subtract(stats.getExpense()));
        return stats;
    }


    // 分类统计占比（方便前端图表展示）
    @Override
    public List<CategoryStatsVO> categoryStats(LocalDate startDate, LocalDate endDate, String type) {

        //允许type出现空格和小写字母，但内容要对，下面判断
        //trim()：干掉空格
        //toUpperCase()：统统变大写
        //按照最基础的 Unicode 英文字母映射规则转换大小写
        type = (type == null) ? null : type.trim().toUpperCase(Locale.ROOT);

        // type 必填且只允许收支：转账不属于"钱花在哪了"
        if (!"EXPENSE".equals(type) && !"INCOME".equals(type)) {
            throw new BizException(1001, "type 只支持 EXPENSE / INCOME");
        }

        List<CategoryStatsVO> result = statsMapper.categoryStats(USER_ID, startDate, endDate, type);

        //判空
        if (result.isEmpty()) {
            return result;   //返回空数组
        }

        // 2. 算出总金额（把所有分类的金额加起来）
        BigDecimal totalAmount = result.stream()
                .map(CategoryStatsVO::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);


        // 3. 防坑：如果总金额是 0，直接设置占比为 0（防止除以 0 报错）
        if (totalAmount.compareTo(BigDecimal.ZERO) == 0) {
            result.forEach(vo -> vo.setRatio(BigDecimal.ZERO));
            return result;
        }

        // 4. 遍历每个分类，计算占比
        for (CategoryStatsVO vo : result) {
            // 除法计算：BigDecimal result = 被除数.divide(除数, 保留小数位数, 舍入模式);
            // 必须指定保留 4 位小数，四舍五入 (RoundingMode.HALF_UP)
            BigDecimal ratio = vo.getAmount().divide(totalAmount, 4, RoundingMode.HALF_UP);
            vo.setRatio(ratio);
            //多表查询，不会出现category_id为null的情况，所以不用判断
        }

        return result;
    }


    /** 查询指定时间段的商户排行榜，返回前 limit 个商户 */
    @Override
    public List<MerchantStatsVO> topMerchants(LocalDate startDate,
                                              LocalDate endDate,
                                              String type,
                                              int limit) {
        String t = (type == null || type.isBlank())
                ? "EXPENSE"
                : type.trim().toUpperCase(Locale.ROOT);

        if (!"EXPENSE".equals(t) && !"INCOME".equals(t)) {
            throw new BizException(1001, "type 只支持 EXPENSE / INCOME");
        }

        // 限制 limit 范围 [1, 50]
        int n = Math.min(Math.max(limit, 1), 50);
        return statsMapper.topMerchants(USER_ID, startDate, endDate, t, n);
    }
}
