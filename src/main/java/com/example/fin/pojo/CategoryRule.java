package com.example.fin.pojo;


import lombok.Data;

// 分类规则类（映射数据库表 category_rule ）
// MyBatis 映射 record 要靠构造器参数名匹配，容易踩坑；普通 Bean 最稳
@Data
public class CategoryRule {
    private String keyword;
    private Long categoryId;
    private int priority;
}