package com.tony.log4m.bots.commands;

import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import com.pengrad.telegrambot.model.request.InlineKeyboardButton;
import com.tony.log4m.bots.enums.Command;
import com.tony.log4m.models.entity.Bill;
import com.tony.log4m.service.AccountService;
import com.tony.log4m.service.BillService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * BillCommand 单元测试
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("BillCommand 测试")
class BillCommandTest {

    @Mock
    private BillService billService;

    @Mock
    private AccountService accountService;

    private BillCommand billCommand;

    @BeforeEach
    void setUp() {
        billCommand = new BillCommand(billService, accountService);
    }

    @Test
    @DisplayName("月度总结 - 分类为 null 或空串时归入未分类且不抛异常")
    void testBuildQueryView_WhenMonthSummaryHasNullAndBlankCategory() {
        mockQueryBills(List.of(
                bill("202503", null, new BigDecimal("12.50")),
                bill("202503", "", new BigDecimal("7.50")),
                bill("202503", "餐饮", new BigDecimal("30.00"))
        ));

        BillCommand.QueryView view = billCommand.buildQueryView(Command.MONTH_SUMMARY_QUERY, "202503");

        assertTrue(view.text().contains("202503总计：50.00元"));
        assertTrue(view.text().contains("餐饮"));
        assertTrue(view.text().contains("¥30.00"));
        assertTrue(view.text().contains("未分类"));
        assertTrue(view.text().contains("¥20.00"));
    }

    @Test
    @DisplayName("年度查询带年份参数 - 标题显示对应年份并生成翻页按钮")
    void testBuildQueryView_WhenYearWithParam() {
        mockQueryBills(List.of(
                bill("202503", "餐饮", new BigDecimal("100.00")),
                bill("202503", "交通", new BigDecimal("50.00"))
        ));

        BillCommand.QueryView view = billCommand.buildQueryView(Command.YEAR, "2025");

        assertTrue(view.text().contains("2025年度总计：150.00元"));
        assertTrue(view.text().contains("2025年3月"));
        assertTrue(view.text().contains("¥150.00"));

        InlineKeyboardButton[][] rows = view.markup().inlineKeyboard();
        assertEquals(2, rows.length);
        assertEquals("year_view::2025::month", rows[0][0].callbackData());
        assertEquals("year_view::2025::category", rows[0][1].callbackData());
        assertEquals("help_exec::year::2024", rows[1][0].callbackData());
        assertEquals("help_exec::year::2026", rows[1][1].callbackData());
    }

    @Test
    @DisplayName("年度查询缺省参数 - 默认使用当前年份")
    void testBuildQueryView_WhenYearWithoutParam() {
        mockQueryBills(List.of());

        int currentYear = LocalDate.now().getYear();
        BillCommand.QueryView view = billCommand.buildQueryView(Command.YEAR, "");

        assertTrue(view.text().contains(currentYear + "年度总计：0.00元"));
    }

    @Test
    @DisplayName("年度按分类视图 - 正常汇总含 null 分类的账单")
    void testBuildYearView_WhenCategoryViewWithNullCategory() {
        mockQueryBills(List.of(
                bill("202501", null, new BigDecimal("25.00")),
                bill("202502", "水果", new BigDecimal("15.00"))
        ));

        BillCommand.QueryView view = billCommand.buildYearView(2025, "category");

        assertTrue(view.text().contains("2025年度统计总计：40.00元"));
        assertTrue(view.text().contains("按分类统计"));
        assertTrue(view.text().contains("未分类"));
        assertTrue(view.text().contains("¥25.00"));
        assertTrue(view.text().contains("水果"));
        assertTrue(view.text().contains("¥15.00"));
    }

    @SuppressWarnings("unchecked")
    private void mockQueryBills(List<Bill> bills) {
        LambdaQueryChainWrapper<Bill> chain = mock(LambdaQueryChainWrapper.class, invocation ->
                "list".equals(invocation.getMethod().getName()) ? bills : invocation.getMock()
        );
        when(billService.lambdaQuery()).thenReturn(chain);
    }

    private Bill bill(String billMonth, String categoryName, BigDecimal amount) {
        return Bill.builder()
                .billDate(LocalDate.of(2025, 3, 1))
                .billMonth(billMonth)
                .categoryName(categoryName)
                .amount(amount)
                .note("测试")
                .build();
    }
}
