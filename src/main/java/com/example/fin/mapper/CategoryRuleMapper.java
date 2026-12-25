package com.example.fin.mapper;

import com.example.fin.pojo.CategoryRule;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

// 分类规则映射接口（对应数据库表 category_rule ）
@Mapper
public interface CategoryRuleMapper {

    //获取所有分类规则
    List<CategoryRule> selectEnabled(@Param("userId") Long userId);


    //记忆分类，即添加分类规则
    int upsert(@Param("userId") Long userId,
               @Param("keyword") String keyword,
               @Param("categoryId") Long categoryId,
               @Param("priority") int priority);
}
