package com.example.fin.mapper;


import com.example.fin.dto.CategoryStatsVO;
import com.example.fin.dto.MerchantStatsVO;
import com.example.fin.dto.MonthlyStatsVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface StatsMapper {
    /** 查询月度总览 */
    MonthlyStatsVO monthlyStats(@Param("userId") Long userId,
                                @Param("startDate") LocalDate startDate,
                                @Param("endDate") LocalDate endDate);


    // 分类统计占比（方便前端图表展示）
    List<CategoryStatsVO> categoryStats(@Param("userId") Long userId,
                                        @Param("startDate") LocalDate startDate,
                                        @Param("endDate") LocalDate endDate,
                                        @Param("type") String type);



    /** 去数据库里查询“商户消费/收入排行榜，返回前limit个商户、金额和笔数 */
    List<MerchantStatsVO> topMerchants(@Param("userId") Long userId,
                                       @Param("startDate") LocalDate startDate,
                                       @Param("endDate") LocalDate endDate,
                                       @Param("type") String type,   //支出还是收入
                                       @Param("limit") int limit);   //取前limit名


}
