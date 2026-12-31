package com.tony.log4m.task;

import com.tony.log4m.models.entity.Bill;
import com.tony.log4m.service.AccountService;
import com.tony.log4m.service.BillService;
import com.tony.log4m.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ExtendWith(MockitoExtension.class)
@DisplayName("SummaryPushTask 测试")
class SummaryPushTaskTest {

    @Mock
    private BillService billService;
    @Mock
    private AccountService accountService;
    @Mock
    private UserService userService;

    private SummaryPushTask task;

    @BeforeEach
    void setUp() {
        task = new SummaryPushTask(billService, accountService, userService);
    }

    @Test
    @DisplayName("周报 - 无记录时返回空提示")
    void testBuildWeeklyText_WhenEmpty() {
        String text = task.buildWeeklyText(LocalDate.of(2026, 12, 21), LocalDate.of(2026, 12, 27), List.of());
        assertTrue(text.contains("本周消费总结（12-21 ~ 12-27）"));
        assertTrue(text.contains("本周暂无支出记录"));
    }

    @Test
    @DisplayName("周报 - 统计总额、笔数并仅保留分类 Top5")
    void testBuildWeeklyText_Top5Categories() {
        List<Bill> bills = List.of(
                bill("餐饮", "100"),
                bill("交通", "80"),
                bill("购物", "60"),
                bill("水果", "40"),
                bill(null, "20"),
                bill("其他小额", "5")
        );

        String text = task.buildWeeklyText(LocalDate.of(2026, 12, 21), LocalDate.of(2026, 12, 27), bills);

        assertTrue(text.contains("总支出：¥305（共 6 笔）"));
        assertTrue(text.contains("餐饮"));
        assertTrue(text.contains("未分类"));
        assertFalse(text.contains("其他小额"));
    }

    @Test
    @DisplayName("月报 - 无记录时返回空提示")
    void testBuildMonthlyText_WhenEmpty() {
        String text = task.buildMonthlyText(YearMonth.of(2026, 12), List.of(), new BigDecimal("2500"));
        assertTrue(text.contains("2026年12月消费总结"));
        assertTrue(text.contains("上月暂无支出记录"));
    }

    @Test
    @DisplayName("月报 - 展示预算结余与超支")
    void testBuildMonthlyText_BudgetSurplusAndOverspend() {
        List<Bill> bills = List.of(
                bill("餐饮", "1200.50"),
                bill("交通", "300.00")
        );

        String surplus = task.buildMonthlyText(YearMonth.of(2026, 12), bills, new BigDecimal("2500"));
        assertTrue(surplus.contains("总支出：¥1500.5（共 2 笔）"));
        assertTrue(surplus.contains("预算：¥2500（结余 ¥999.5）"));
        assertTrue(surplus.contains("餐饮"));

        String overspend = task.buildMonthlyText(YearMonth.of(2026, 12), bills, new BigDecimal("1000"));
        assertTrue(overspend.contains("预算：¥1000（超支 ¥500.5）"));
    }

    private Bill bill(String categoryName, String amount) {
        return Bill.builder()
                .categoryName(categoryName)
                .amount(new BigDecimal(amount))
                .build();
    }
}
