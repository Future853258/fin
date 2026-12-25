package com.example.fin.service;

import com.example.fin.mapper.CategoryRuleMapper;
import com.example.fin.pojo.Bill;
import com.example.fin.pojo.CategoryRule;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;


// 账单类型分类器实现类
//为一条账单添加分类
@Slf4j
@Service
@RequiredArgsConstructor
public class BillClassifierImpl implements BillClassifier {

    private static final long USER_ID = 1L;

    private final CategoryRuleMapper categoryRuleMapper;

    /** 规则快照：全部装内存，避免每条账单查一次库 */
    private volatile List<CategoryRule> rules = List.of();
    private volatile boolean loaded = false;

    @Override
    public void apply(Bill bill) {
        //已有分类，人工定义的，不变
        if (bill.getCategoryId() != null && bill.getCategoryId() > 0) return;

        //获取分类规则
        ensureLoaded();
        /**按规则顺序找第一条命中的，没有返回 null */
        CategoryRule hit = match(toText(bill));

        if (hit == null) {
            //没有命中任何规则，分类为 0 + NONE
            bill.setCategoryId(0L);              // ← 坑 2：null 会插库失败
            bill.setCategorySource("NONE");
        } else {
            //对应三种分类来源：人工定义MANUAL、规则RULE、没有就默认NONE
            //MANUAL是人工定义，优先级最高
            //RULE是规则定义，即根据映射规则查询而来
            bill.setCategoryId(hit.getCategoryId());
            bill.setCategorySource("RULE");
        }

    }

    /** 按规则顺序找第一条命中的，没有返回 null */
    private CategoryRule match(String text) {
        if (text == null) {
            return null;
        }

        for (CategoryRule rule : rules) {
            if (rule == null) {
                continue;
            }

            String keyword = rule.getKeyword();

            // 空串 / 纯空格 / null 都跳过，否则一条脏规则会命中所有账单
            if (keyword == null || keyword.isBlank()) {
                continue;
            }

            // 没有有效分类 id 的规则没有意义，跳过，避免 setCategoryId(null)
            Long categoryId = rule.getCategoryId();
            if (categoryId == null || categoryId <= 0) {
                continue;
            }

            // text 已经小写，keyword 也要小写；trim 处理前后空格
            String needle = keyword.trim().toLowerCase(Locale.ROOT);
            if (needle.isEmpty()) {
                continue;
            }

            if (text.contains(needle)) {
                return rule;
            }
        }
        return null;
    }



    /** "商户名 + 商品说明" 拼一起，统一小写 */
    private String toText(Bill b) {
        String merchant = b.getMerchant() == null ? "" : b.getMerchant();
        String product  = b.getProduct()  == null ? "" : b.getProduct();
        return (merchant + " " + product).toLowerCase(Locale.ROOT);
    }



    public void ensureLoaded() {
        if (!loaded)  reload();
    }


    @Override
    public void reload() {
        rules = categoryRuleMapper.selectEnabled(USER_ID);
        loaded = true;
        log.info("分类规则已重新加载，共 {} 条", rules.size());
    }
}
