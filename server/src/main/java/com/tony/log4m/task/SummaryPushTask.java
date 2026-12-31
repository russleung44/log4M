package com.tony.log4m.task;

import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.request.SendMessage;
import com.pengrad.telegrambot.response.BaseResponse;
import com.tony.log4m.bots.commands.BillCommand;
import com.tony.log4m.bots.core.MoneyBot;
import com.tony.log4m.enums.TransactionType;
import com.tony.log4m.models.entity.Bill;
import com.tony.log4m.models.entity.User;
import com.tony.log4m.service.AccountService;
import com.tony.log4m.service.BillService;
import com.tony.log4m.service.UserService;
import com.tony.log4m.utils.MoneyUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 消费总结定时推送任务（每周日 21:00 / 每月 1 号 09:00）
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SummaryPushTask {

    private static final DateTimeFormatter SHORT_DATE = DateTimeFormatter.ofPattern("MM-dd");
    private static final DateTimeFormatter MONTH_KEY = DateTimeFormatter.ofPattern("yyyyMM");
    private static final int WEEKLY_TOP_LIMIT = 5;

    private final BillService billService;
    private final AccountService accountService;
    private final UserService userService;

    /**
     * 每周日 21:00 推送本周消费总结
     */
    @Scheduled(cron = "0 0 21 * * SUN")
    public void pushWeeklySummary() {
        LocalDate end = LocalDate.now();
        LocalDate start = end.with(DayOfWeek.MONDAY);
        List<Bill> bills = billService.lambdaQuery()
                .eq(Bill::getTransactionType, TransactionType.EXPENSE)
                .ge(Bill::getBillDate, start)
                .le(Bill::getBillDate, end)
                .list();
        broadcast(buildWeeklyText(start, end, bills));
    }

    /**
     * 每月 1 号 09:00 推送上月消费总结
     */
    @Scheduled(cron = "0 0 9 1 * *")
    public void pushMonthlySummary() {
        YearMonth lastMonth = YearMonth.now().minusMonths(1);
        List<Bill> bills = billService.lambdaQuery()
                .eq(Bill::getTransactionType, TransactionType.EXPENSE)
                .eq(Bill::getBillMonth, lastMonth.format(MONTH_KEY))
                .list();
        broadcast(buildMonthlyText(lastMonth, bills, accountService.getBudget()));
    }

    String buildWeeklyText(LocalDate start, LocalDate end, List<Bill> bills) {
        String header = String.format("📊 本周消费总结（%s ~ %s）\n---------\n",
                start.format(SHORT_DATE), end.format(SHORT_DATE));
        if (bills.isEmpty()) {
            return header + "本周暂无支出记录";
        }
        BigDecimal total = sumAmount(bills);
        return header
                + String.format("总支出：¥%s（共 %d 笔）\n", MoneyUtil.formatBigDecimal(total), bills.size())
                + "---------\n分类 Top" + WEEKLY_TOP_LIMIT + "：\n"
                + BillCommand.buildCategoryBreakdown(bills, WEEKLY_TOP_LIMIT);
    }

    String buildMonthlyText(YearMonth month, List<Bill> bills, BigDecimal budget) {
        String header = String.format("📊 %d年%d月消费总结\n---------\n", month.getYear(), month.getMonthValue());
        if (bills.isEmpty()) {
            return header + "上月暂无支出记录";
        }
        BigDecimal total = sumAmount(bills);
        StringBuilder sb = new StringBuilder(header);
        sb.append(String.format("总支出：¥%s（共 %d 笔）\n", MoneyUtil.formatBigDecimal(total), bills.size()));
        if (budget != null && budget.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal diff = budget.subtract(total);
            String status = diff.compareTo(BigDecimal.ZERO) >= 0
                    ? "结余 ¥" + MoneyUtil.formatBigDecimal(diff)
                    : "超支 ¥" + MoneyUtil.formatBigDecimal(diff.abs());
            sb.append(String.format("预算：¥%s（%s）\n", MoneyUtil.formatBigDecimal(budget), status));
        }
        sb.append("---------\n分类汇总：\n")
                .append(BillCommand.buildCategoryBreakdown(bills));
        return sb.toString();
    }

    private static BigDecimal sumAmount(List<Bill> bills) {
        return bills.stream()
                .map(Bill::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private void broadcast(String text) {
        try {
            TelegramBot bot = MoneyBot.getBot();
            List<User> users = userService.listAll();
            if (bot == null || users.isEmpty()) {
                return;
            }
            for (User user : users) {
                try {
                    BaseResponse response = bot.execute(new SendMessage(user.getTgUserId(), text));
                    if (!response.isOk()) {
                        log.warn("定时总结推送用户{}失败：{}", user.getTgUserId(), response.errorCode());
                    }
                } catch (Exception e) {
                    log.warn("定时总结推送用户{}异常", user.getTgUserId(), e);
                }
            }
        } catch (Exception e) {
            log.warn("定时总结推送失败", e);
        }
    }
}
