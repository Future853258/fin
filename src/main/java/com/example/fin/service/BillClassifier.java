package com.example.fin.service;

import com.example.fin.pojo.Bill;

public interface BillClassifier {
    /** 给一条账单打分类：命中写 categoryId + RULE；没命中写 0 + NONE */
    void apply(Bill bill);
    /** 规则表变化后重新加载（"记住商户"功能要用）
     也可以理解为刷新分类规则缓存，但每次首次分类时必须重新加载 */
    void reload();
}
