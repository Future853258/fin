package com.example.fin.controller;

import com.example.fin.common.Result;
import com.example.fin.dto.CategoryStatsVO;
import com.example.fin.dto.MonthlyStatsVO;
import com.example.fin.exception.BizException;
import com.example.fin.service.StatsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/stats")
public class StatsController {


    private final StatsService statsService;


    //月度总览,返回当前月的总金额、总支出、总收入等统计数据
    @GetMapping("/monthly")
    //required = false 表示参数不是必填项，默认值为 null，不指定时使用默认值
    public Result<MonthlyStatsVO> monthlyStats(@RequestParam(required = false)
                                               @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
                                               @RequestParam(required = false)
                                               @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            throw new BizException(1001, "开始日期不能晚于结束日期");
        }
        log.info("查询月度总览，开始日期：{}，结束日期：{}", startDate, endDate);
        return Result.success(statsService.getMonthlyStats(startDate, endDate));
    }


    // 分类统计占比（方便前端图表展示）
    @GetMapping("/category")
    public Result<List<CategoryStatsVO>> getCategoryStats(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            //确认是支出、收入，默认支出统计，默认值为 EXPENSE
            @RequestParam(required = false, defaultValue = "EXPENSE") String type) {

        // 1. 防手滑：日期选反了直接报错
        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            throw new BizException(1001, "开始日期不能晚于结束日期");
        }

        List<CategoryStatsVO> result = statsService.categoryStats(startDate, endDate, type);
        return Result.success(result);
    }
}
