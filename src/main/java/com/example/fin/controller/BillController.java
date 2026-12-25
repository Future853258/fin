package com.example.fin.controller;


import com.example.fin.common.PageResult;
import com.example.fin.common.Result;
import com.example.fin.dto.BillQueryDTO;
import com.example.fin.dto.BillUpdateDTO;
import com.example.fin.dto.BillVO;
import com.example.fin.dto.CategoryStatsVO;
import com.example.fin.mapper.CategoryRuleMapper;
import com.example.fin.service.BillServce;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.logging.Logger;

@Slf4j
@RestController
@RequestMapping("/api/bills")
@RequiredArgsConstructor
public class BillController {

    private final BillServce billServce;


    //分页查询和条件查询
    @GetMapping
    public Result<PageResult<BillVO>> page(BillQueryDTO b) {
        return Result.success(billServce.page(b));

    }

    //查询单条记录
    @GetMapping("/{id}")
    public Result<BillVO> get(@PathVariable Long id) {
        log.info("查询单条记录，ID：{}", id);
        return Result.success(billServce.getBill(id));
    }



    //更新单条记录
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody BillUpdateDTO dto) {
        log.info("更新单条记录，ID：{}，DTO：{}", id, dto);
        billServce.updateBill(id, dto);
        return Result.success();
    }


    //删除单条记录，软删除，deleted = 1
    @DeleteMapping("/{id}")
    public Result<BillVO> delete(@PathVariable Long id) {
        log.info("删除单条记录，ID：{}", id);
        billServce.deleteBill(id);
        return Result.success();
    }
}
