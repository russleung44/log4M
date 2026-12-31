package com.tony.log4m.bots.commands;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import com.pengrad.telegrambot.model.request.InlineKeyboardButton;
import com.pengrad.telegrambot.model.request.InlineKeyboardMarkup;
import com.pengrad.telegrambot.request.SendMessage;
import com.tony.log4m.bots.enums.Command;
import com.tony.log4m.models.entity.Bill;
import com.tony.log4m.service.AccountService;
import com.tony.log4m.service.BillService;
import com.tony.log4m.utils.MoneyUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * @author Tony
 * @since 4/11/2025
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BillCommand implements CommandStrategy {

    private final BillService billService;
    private final AccountService accountService;

    @Override
    public SendMessage execute(Command command, String param, Long chatId) {
        if (Command.BUDGET == command) {
            if (param == null || param.isEmpty()) {
                return new SendMessage(chatId, "请输入预算金额");
            }
            accountService.getOrCreateDefaultAccount().setBudget(new BigDecimal(param)).updateById();
            return new SendMessage(chatId, "预算设置成功");
        }
        QueryView view = buildQueryView(command, param);
        return new SendMessage(chatId, view.text()).replyMarkup(view.markup());
    }

    public QueryView buildQueryView(Command command, String param) {
        List<Bill> bills = fetchBillsByCommand(command, param);
        return new QueryView(generateTemplate(command, param, bills), createKeyboardMarkup(command, param, bills));
    }

    public QueryView buildYearView(int year, String viewType) {
        List<Bill> bills = billService.lambdaQuery()
                .likeRight(Bill::getBillMonth, String.valueOf(year))
                .list();
        BigDecimal total = calculateTotalAmount(bills);

        StringBuilder template = new StringBuilder();
        template.append(String.format("%d年度统计总计：%.2f元%n---------%n", year, total));
        if ("month".equals(viewType)) {
            template.append("按月统计\n---------\n").append(buildMonthlyBreakdown(bills, year));
        } else if ("category".equals(viewType)) {
            template.append("按分类统计\n---------\n").append(buildCategoryBreakdown(bills));
        }
        return new QueryView(template.toString(), buildYearKeyboard(year));
    }

    /**
     * 根据命令查询账单列表
     */
    private List<Bill> fetchBillsByCommand(Command command, String param) {
        try {
            return switch (command) {
                case TODAY -> billService.lambdaQuery()
                        .eq(Bill::getBillDate, DateUtil.today())
                        .orderByDesc(Bill::getBillDate)
                        .orderByDesc(Bill::getBillId)
                        .list();
                case YESTERDAY -> billService.lambdaQuery()
                        .eq(Bill::getBillDate, DateUtil.yesterday().toDateStr())
                        .orderByDesc(Bill::getBillDate)
                        .orderByDesc(Bill::getBillId)
                        .list();
                case LAST_MONTH, LAST_MONTH_SUMMARY -> {
                    String lastMonth = MoneyUtil.getMonth(DateUtil.lastMonth().toLocalDateTime().toLocalDate());
                    yield billService.lambdaQuery()
                            .eq(Bill::getBillMonth, lastMonth)
                            .orderByAsc(Bill::getBillDate)
                            .orderByAsc(Bill::getBillId)
                            .list();
                }
                case THIS_MONTH, THIS_MONTH_SUMMARY -> {
                    String currentMonth = MoneyUtil.getMonth(LocalDate.now());
                    yield billService.lambdaQuery()
                            .eq(Bill::getBillMonth, currentMonth)
                            .orderByAsc(Bill::getBillDate)
                            .orderByAsc(Bill::getBillId)
                            .list();
                }
                case MONTH_SUMMARY_QUERY, MONTH_DETAIL_QUERY -> billService.lambdaQuery()
                        .eq(Bill::getBillMonth, param)
                        .orderByAsc(Bill::getBillDate)
                        .orderByAsc(Bill::getBillId)
                        .list();
                case DATE_QUERY -> billService.lambdaQuery()
                        .eq(Bill::getBillDate, param)
                        .orderByAsc(Bill::getBillDate)
                        .orderByAsc(Bill::getBillId)
                        .list();
                case YEAR -> billService.lambdaQuery()
                        .likeRight(Bill::getBillMonth, String.valueOf(resolveYear(param)))
                        .orderByAsc(Bill::getBillMonth)
                        .orderByAsc(Bill::getBillDate)
                        .orderByAsc(Bill::getBillId)
                        .list();
                default -> new ArrayList<>();
            };
        } catch (Exception e) {
            log.error("Error fetching bills: {}", e.getMessage());
            return new ArrayList<>();
        }
    }

    /**
     * 计算账单总金额
     */
    private BigDecimal calculateTotalAmount(List<Bill> bills) {
        if (CollUtil.isEmpty(bills)) {
            return BigDecimal.ZERO;
        }

        return bills.stream()
                .map(Bill::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * 生成消息模板
     */
    private String generateTemplate(Command command, String param, List<Bill> bills) {
        // 计算总金额
        BigDecimal amount = calculateTotalAmount(bills);
        String description;

        switch (command) {
            case MONTH_SUMMARY_QUERY, MONTH_DETAIL_QUERY, DATE_QUERY -> description = param;
            case YEAR -> description = resolveYear(param) + "年度";
            default -> description = command.getDesc();
        }

        StringBuilder template = new StringBuilder();
        template.append(String.format("%s总计：%.2f元%n---------\n", description, amount));

        switch (command) {
            case YEAR -> {
                int year = resolveYear(param);
                template.append("按月统计\n---------\n")
                        .append(buildMonthlyBreakdown(bills, year))
                        .append("\n💡 点击下方按钮切换视图");
            }
            case MONTH_SUMMARY_QUERY, LAST_MONTH_SUMMARY, THIS_MONTH_SUMMARY ->
                    template.append(buildCategoryBreakdown(bills));
        }

        return template.toString();
    }

    private int resolveYear(String param) {
        return (param != null && !param.isEmpty()) ? Integer.parseInt(param) : LocalDate.now().getYear();
    }

    private String buildMonthlyBreakdown(List<Bill> bills, int year) {
        StringBuilder sb = new StringBuilder();
        Map<String, BigDecimal> monthlyTotals = bills.stream()
                .collect(Collectors.groupingBy(
                        Bill::getBillMonth,
                        Collectors.reducing(BigDecimal.ZERO, Bill::getAmount, BigDecimal::add)
                ));
        for (int month = 1; month <= 12; month++) {
            String monthKey = String.format("%d%02d", year, month);
            BigDecimal monthTotal = monthlyTotals.getOrDefault(monthKey, BigDecimal.ZERO);
            String monthName = String.format("%d年%d月", year, month);
            int padding = Math.max(0, 12 - calculateDisplayWidth(monthName));
            sb.append(String.format("%s%s  ¥%.2f\n", monthName, " ".repeat(padding), monthTotal));
        }
        return sb.toString();
    }

    public static String buildCategoryBreakdown(List<Bill> bills) {
        return buildCategoryBreakdown(bills, 0);
    }

    public static String buildCategoryBreakdown(List<Bill> bills, int limit) {
        StringBuilder sb = new StringBuilder();
        Map<String, Double> categoryMap = bills.stream()
                .collect(Collectors.groupingBy(
                        b -> StrUtil.blankToDefault(b.getCategoryName(), "未分类"),
                        Collectors.summingDouble(b -> b.getAmount().doubleValue())
                ));
        int categoryLength = Math.max(
                categoryMap.keySet().stream().mapToInt(String::length).max().orElse(10),
                10
        );
        var stream = categoryMap.entrySet().stream()
                .sorted(Map.Entry.comparingByValue(Comparator.reverseOrder()));
        if (limit > 0) {
            stream = stream.limit(limit);
        }
        stream.forEach(entry -> {
            String categoryName = entry.getKey();
            int padding = Math.max(0, categoryLength * 2 - calculateDisplayWidth(categoryName));
            sb.append(String.format("%s%s  ¥%.2f\n", categoryName, " ".repeat(padding), entry.getValue()));
        });
        return sb.toString();
    }

    private static int calculateDisplayWidth(String str) {
        if (str == null) return 0;
        int width = 0;
        for (char c : str.toCharArray()) {
            if (Character.UnicodeBlock.of(c).equals(Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS)) {
                width += 2; // 中文字符占2个字符宽度
            } else {
                width += 1; // 英文字符占1个字符宽度
            }
        }
        return width;
    }

    /**
     * 创建键盘按钮
     */
    private InlineKeyboardMarkup createKeyboardMarkup(Command command, String param, List<Bill> bills) {
        switch (command) {
            case YEAR -> {
                return buildYearKeyboard(resolveYear(param));
            }
            case MONTH_SUMMARY_QUERY, LAST_MONTH_SUMMARY, THIS_MONTH_SUMMARY -> {
                return new InlineKeyboardMarkup();
            }
        }
        InlineKeyboardMarkup inlineKeyboardMarkup = new InlineKeyboardMarkup();
        for (Bill bill : bills) {
            InlineKeyboardButton button = new InlineKeyboardButton(formatBillForButton(bill))
                    .callbackData("bill::" + bill.getBillId());
            inlineKeyboardMarkup.addRow(button);
        }
        return inlineKeyboardMarkup;
    }

    private InlineKeyboardMarkup buildYearKeyboard(int year) {
        InlineKeyboardMarkup markup = new InlineKeyboardMarkup();
        markup.addRow(
                new InlineKeyboardButton("📊 按月查看").callbackData("year_view::" + year + "::month"),
                new InlineKeyboardButton("📈 按分类查看").callbackData("year_view::" + year + "::category")
        );
        markup.addRow(
                new InlineKeyboardButton("◀ " + (year - 1)).callbackData("help_exec::year::" + (year - 1)),
                new InlineKeyboardButton((year + 1) + " ▶").callbackData("help_exec::year::" + (year + 1))
        );
        return markup;
    }

    private String formatBillForButton(Bill bill) {
        return "%s ¥%s %s %s"
                .formatted(
                        bill.getBillDate(),
                        bill.getAmount().stripTrailingZeros().toPlainString(),
                        StrUtil.nullToEmpty(bill.getNote()),
                        StrUtil.nullToEmpty(bill.getCategoryName())
                );
    }

    public record QueryView(String text, InlineKeyboardMarkup markup) {}
}

