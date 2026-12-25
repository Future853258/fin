package com.example.fin.service;


import com.example.fin.common.PageResult;
import com.example.fin.dto.BillQueryDTO;
import com.example.fin.dto.BillUpdateDTO;
import com.example.fin.dto.BillVO;
import com.example.fin.exception.BizException;
import com.example.fin.mapper.BillMapper;
import com.example.fin.mapper.CategoryRuleMapper;
import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;


@Slf4j
@Service
@RequiredArgsConstructor
public class BillServiceImpl implements BillServce {


    private static final Long USER_ID = 1L;

    //默认的优先级，记录的规则优先级更高，为10
    private static final int REMEMBER_PRIORITY = 10;

    /** 每页最多 100 条，防止前端传 size=99999 把库打挂 */
    private static final int MAX_PAGE_SIZE = 100;

    private final BillMapper billMapper;
    private final CategoryRuleMapper categoryRuleMapper;
    private final BillClassifier classifier;




    //分页查询和条件查询
    @Override
    public PageResult<BillVO> page(BillQueryDTO b) {
        // ① 先做越界校验（必须在 startPage 之前，不能夹在 startPage 和查询中间）
        int pageNum  = Math.max(b.getPage(), 1);
        int pageSize = Math.min(Math.max(b.getSize(), 1), MAX_PAGE_SIZE);

        //执行分页操作
        PageHelper.startPage(pageNum, pageSize);

        //查询任务列表
        List<BillVO> bills = billMapper.pageSelect(USER_ID, b);


        //封装
        //强转为page对象获取总记录数
        Page<BillVO> info = (Page<BillVO>) bills;

        return new PageResult<>(info.getTotal(), info.getResult());


    }

    //查询单条记录
    @Override
    public BillVO getBill(Long id) {
        BillVO bill = billMapper.selectById(USER_ID, id);
        if (bill == null) {
            throw new BizException(2001, "账单不存在");
        }
        return bill;
    }



    //更新单条记录
    @Override
    public void updateBill(Long id, BillUpdateDTO dto) {
        // 没有要改的字段，直接拦掉（否则 SQL 语法错 → 500）
        if (dto.getCategoryId() == null && dto.getRemark() == null) {
            throw new BizException(1001, "没有要修改的字段");
        }

        //判断是否存在
        //不存在getBill会直接抛出异常
        BillVO bill = getBill(id);

        //更新
        billMapper.updateById(id, USER_ID, dto);

        // 只有勾了“记住”，并且这次确实改了分类，才写规则
        if (Boolean.TRUE.equals(dto.getRemember())
                && dto.getCategoryId() != null
                && dto.getCategoryId() > 0) {
            rememberMerchant(bill.getMerchant(), dto.getCategoryId());
        }
    }

    private void rememberMerchant(String merchant, Long categoryId) { //获取交易对方名称和分类id
        String keyword = normalizeKeyword(merchant);
        if (keyword == null) {
            return;
        }

        // 写规则
        try {
            categoryRuleMapper.upsert(USER_ID, keyword, categoryId, REMEMBER_PRIORITY);
            //分类器（classifier）是把规则放在“内存”里查的，所以要手动刷新内存中的规则，防止分类器使用旧的规则
            classifier.reload();   // 关键：让内存快照立刻生效
            log.info("已记住商户：{} -> {}", keyword, categoryId);
        } catch (Exception e) {
            // 记规则失败，不能让这次人工分类也失败,所以不抛出异常，只记录日志
            // 因为“修改账单”是主任务，而“记住商户规则”只是附赠的福利。绝不能因为赠品没拿到，就把主餐给砸了。
            log.warn("记住商户失败：{}", keyword, e);
        }


    }

    //清理交易对方名称，去除垃圾，保留关键内容，提高命中率
    private String normalizeKeyword(String merchant) {
        if (merchant == null) {
            return null;
        }

        // "中国银行(1038)" -> "中国银行"
        String s = merchant.trim().replaceAll("[（(].*?[）)]", "").trim();

        if (s.length() < 2 || s.length() > 64) {
            return null;
        }
        if ("/".equals(s) || "-".equals(s) || s.matches("\\d+")) {
            return null;
        }
        return s;
    }


    //删除单条记录，软删除，deleted = 1
    @Override
    public void deleteBill(Long id) {
        //判断是否存在
        //不存在getBill会直接抛出异常
        BillVO bill = getBill(id);

        //删除
        billMapper.softDelete(id, USER_ID);
    }


}
