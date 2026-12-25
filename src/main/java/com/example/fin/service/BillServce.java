package com.example.fin.service;


import com.example.fin.common.PageResult;
import com.example.fin.dto.BillQueryDTO;
import com.example.fin.dto.BillUpdateDTO;
import com.example.fin.dto.BillVO;

public interface BillServce {


    //分页查询和条件查询
    PageResult<BillVO> page(BillQueryDTO b);

    //查询单条记录
    BillVO getBill(Long id);

    //更新单条记录
    void updateBill(Long id, BillUpdateDTO dto);

    //删除单条记录，软删除，deleted = 1
    void deleteBill(Long id);
}
