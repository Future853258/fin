package com.example.fin.service;

import com.example.fin.dto.CategoryStatsVO;
import com.example.fin.dto.MerchantStatsVO;
import com.example.fin.dto.MonthlyStatsVO;

import java.time.LocalDate;
import java.util.List;

public interface StatsService {

    /** 查询月度总览 */
    MonthlyStatsVO getMonthlyStats(LocalDate startDate, LocalDate endDate);

    /** 查询分类统计占比，方便前端图表展示 */
    List<CategoryStatsVO> categoryStats(LocalDate startDate, LocalDate endDate, String type);


    /** 查询指定验收支类型与查询数量，返回前 limit 个商户 */
    List<MerchantStatsVO> topMerchants(LocalDate startDate,
                                       LocalDate endDate,
                                       String type,
                                       int limit);
}
