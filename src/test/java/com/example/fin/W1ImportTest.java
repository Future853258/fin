package com.example.fin;

import com.example.fin.dto.ImportResultVO;
import com.example.fin.service.ImportService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.io.InputStream;
import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class W1ImportTest {
    // 当前微信解析器固定使用用户 1。仅统计此用户的模拟单号。
    private static final String SAMPLE = " FROM t_bill WHERE user_id = 1 AND txn_no LIKE 'W1TEST00%'";
    private static final ClassPathResource FILE = new ClassPathResource("bills/wechat-test.xlsx");

    @Autowired
    private ImportService importService;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void checkTestDatabase() {
        assertEquals("fin_test", jdbcTemplate.queryForObject("SELECT DATABASE()", String.class),
                "只允许在 fin_test 中执行导入测试");
        assertEquals(0, sampleCount(), "模拟单号已存在，请检查测试库");
    }

    private ImportResultVO doImport() throws Exception {
        try (InputStream in = FILE.getInputStream()) {
            return importService.importWechat(in, FILE.getFilename());
        }
    }

    @Test
    void firstImport() throws Exception {
        ImportResultVO result = doImport();
        assertEquals(7, result.total());
        assertEquals(7, result.success());
        assertEquals(0, result.duplicate());
        assertEquals(0, result.failed());
        assertEquals(7, sampleCount());
    }

    @Test
    void importTwice() throws Exception {
        assertEquals(7, doImport().success());
        ImportResultVO second = doImport();
        assertEquals(7, second.total());
        assertEquals(0, second.success());
        assertEquals(7, second.duplicate());
        assertEquals(0, second.failed());
        assertEquals(7, sampleCount());
    }

    @Test
    void statsShouldMatchWechat() throws Exception {
        doImport();
        assertEquals(0, new BigDecimal("35.00").compareTo(sumOf("EXPENSE")), "支出合计");
        assertEquals(0, new BigDecimal("100.00").compareTo(sumOf("INCOME")), "收入合计");
        assertEquals(4, countOf("EXPENSE"));
        assertEquals(1, countOf("INCOME"));
        assertEquals(2, countOf("TRANSFER"));
    }

    @Test
    void transferAccounts() throws Exception {
        doImport();
        assertTransfer("W1TEST006", "测试银行卡", "零钱");
        assertTransfer("W1TEST007", "零钱", "测试银行卡");
    }

    private void assertTransfer(String txnNo, String from, String to) {
        assertEquals(1, jdbcTemplate.queryForObject(
                "SELECT COUNT(*)" + SAMPLE + " AND txn_type = 'TRANSFER' AND txn_no = ?"
                        + " AND from_account = ? AND to_account = ?",
                Integer.class, txnNo, from, to), txnNo);
    }

    private int sampleCount() {
        return jdbcTemplate.queryForObject("SELECT COUNT(*)" + SAMPLE, Integer.class);
    }

    private int countOf(String type) {
        return jdbcTemplate.queryForObject("SELECT COUNT(*)" + SAMPLE + " AND txn_type = ?",
                Integer.class, type);
    }

    private BigDecimal sumOf(String type) {
        return jdbcTemplate.queryForObject("SELECT COALESCE(SUM(amount), 0)" + SAMPLE
                + " AND txn_type = ?", BigDecimal.class, type);
    }
}
