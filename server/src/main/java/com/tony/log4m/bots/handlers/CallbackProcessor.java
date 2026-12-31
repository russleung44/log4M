package com.tony.log4m.bots.handlers;

import cn.hutool.core.util.StrUtil;
import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.model.CallbackQuery;
import com.pengrad.telegrambot.model.message.MaybeInaccessibleMessage;
import com.pengrad.telegrambot.model.request.InlineKeyboardButton;
import com.pengrad.telegrambot.model.request.InlineKeyboardMarkup;
import com.pengrad.telegrambot.request.EditMessageText;
import com.pengrad.telegrambot.request.SendMessage;
import com.tony.log4m.bots.commands.BillCommand;
import com.tony.log4m.bots.core.BotUtil;
import com.tony.log4m.bots.core.RemarkSessionManager;
import com.tony.log4m.bots.core.RuleKeywordSessionManager;
import com.tony.log4m.bots.core.ScheduledSessionManager;
import com.tony.log4m.bots.enums.Command;
import com.tony.log4m.exception.Log4mException;
import com.tony.log4m.models.entity.Account;
import com.tony.log4m.models.entity.Bill;
import com.tony.log4m.models.entity.Category;
import com.tony.log4m.models.entity.Rule;
import com.tony.log4m.models.entity.ScheduledBill;
import com.tony.log4m.service.AccountService;
import com.tony.log4m.service.BillService;
import com.tony.log4m.service.CategoryService;
import com.tony.log4m.service.RuleService;
import com.tony.log4m.service.ScheduledBillService;
import com.tony.log4m.utils.MoneyUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

import static com.tony.log4m.enums.TransactionType.EXPENSE;

/**
 * @author Tony
 * @since 4/10/2025
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CallbackProcessor {

    private final BillService billService;
    private final BillCommand billCommand;
    private final RuleService ruleService;
    private final AccountService accountService;
    private final CategoryService categoryService;
    private final ScheduledBillService scheduledBillService;
    private final ScheduledSessionManager scheduledSessionManager;
    private final ScheduledWizardProcessor scheduledWizardProcessor;
    private final RemarkSessionManager remarkSessionManager;
    private final RuleKeywordSessionManager ruleKeywordSessionManager;

    /**
     * 处理所有回调查询
     */
    public void handle(TelegramBot bot, CallbackQuery callbackQuery) {
        String data = callbackQuery.data();
        MaybeInaccessibleMessage message = callbackQuery.maybeInaccessibleMessage();
        Long chatId = message.chat().id();
        Integer messageId = message.messageId();

        try {
            CallbackResult result = processCallbackData(chatId, data);
            InlineKeyboardMarkup markup = result.markup != null ? result.markup : BotUtil.buildKeyboardMarkup(data);

            EditMessageText editRequest = new EditMessageText(chatId, messageId, result.text)
                    .replyMarkup(markup);
            bot.execute(editRequest);

        } catch (NoSuchElementException e) {
            log.warn("数据不存在: {}", e.getMessage());
            bot.execute(new SendMessage(chatId, "⚠️ 数据不存在或已被删除"));
        } catch (Exception e) {
            log.error("回调处理失败: {}", e.getMessage(), e);
            bot.execute(new SendMessage(chatId, "❌ 系统错误，请稍后再试"));
        }
    }


    private String buildBillDetails(String targetId) {
        Bill bill = billService.getOptById(targetId).orElseThrow();
        BigDecimal budget = accountService.getBudget();
        BigDecimal monthAmount = billService.getAmountByMonth(bill.getBillDate().toString());
        return BotUtil.getBillFormatted(bill, budget, monthAmount);
    }


    private void reverseAccountChanges(Account account, Bill bill) {
        BigDecimal amount = bill.getAmount();
        if (bill.getTransactionType() == EXPENSE) {
            account.setBalance(account.getBalance().add(amount))
                    .setConsume(account.getConsume().subtract(amount));
        } else {
            account.setBalance(account.getBalance().subtract(amount))
                    .setIncome(account.getIncome().subtract(amount));
        }
        accountService.update(account);
    }

    private String deleteRule(String ruleId) {
        Rule rule = ruleService.getOptById(ruleId).orElseThrow();
        rule.deleteById();
        return "✅ 规则已删除";
    }

    private String deleteCategory(String categoryId) {
        Category category = categoryService.getOptById(categoryId).orElseThrow();
        category.deleteById();
        return "✅ 分类已删除";
    }

    /**
     * 定时记账详情（bot 消息展示）
     */
    private String buildScheduledDetails(String targetId) {
        return scheduledBillService.buildBotDetails(scheduledBillService.getById(targetId));
    }

    /**
     * 定时记账详情操作按钮：启停 / 立即执行 / 删除
     */
    private InlineKeyboardMarkup buildScheduledMarkup(String targetId) {
        ScheduledBill job = scheduledBillService.getById(targetId);
        boolean enabled = Boolean.TRUE.equals(job.getEnabled());

        InlineKeyboardMarkup markup = new InlineKeyboardMarkup();
        markup.addRow(
                new InlineKeyboardButton(enabled ? "⏸ 停用" : "▶️ 启用").callbackData("scheduled_toggle::" + targetId),
                new InlineKeyboardButton("⚡ 立即执行").callbackData("scheduled_run::" + targetId)
        );
        markup.addRow(new InlineKeyboardButton("🗑 删除").callbackData("scheduled_del::" + targetId));
        return markup;
    }

    private String deleteScheduled(String targetId) {
        ScheduledBill job = scheduledBillService.getOptById(targetId).orElseThrow();
        job.deleteById();
        return "✅ 定时记账[" + job.getName() + "]已删除";
    }

    private String deleteBill(String recordId) {
        Bill bill = billService.getOptById(recordId).orElseThrow();

        Account account = accountService.getOptById(bill.getAccountId()).orElseThrow();
        reverseAccountChanges(account, bill);
        bill.deleteById();

        String currentMonth = MoneyUtil.getMonth(LocalDate.now());
        BigDecimal monthAmount = billService.getAmountByMonth(currentMonth);
        return formatBudgetSummary("✅ 账单删除成功", monthAmount, account.getBudget());
    }

    private String formatBudgetSummary(String title, BigDecimal monthAmount, BigDecimal budget) {
        String template = """
                {}
                ---------
                本月:        {}
                预算:        {}
                可用:        {}
                """;
        return StrUtil.format(
                template,
                title,
                MoneyUtil.formatBigDecimal(monthAmount),
                MoneyUtil.formatBigDecimal(budget),
                MoneyUtil.formatBigDecimal(budget.subtract(monthAmount))
        );
    }


    private CallbackResult processCallbackData(Long chatId, String data) {
        String[] parts = data.split("::");
        String prefix = parts[0];
        String targetId = parts.length > 1 ? parts[1] : null;

        return switch (prefix) {
            case "bill" -> new CallbackResult(buildBillDetails(targetId), null);
            case "rule" -> new CallbackResult(ruleService.buildRuleDetails(targetId), null);
            case "category" -> new CallbackResult(categoryService.buildCategoryDetails(targetId), null);
            case "bill_remark" -> {
                // 开始备注输入会话
                remarkSessionManager.startRemark(chatId, Long.valueOf(targetId));
                yield new CallbackResult("📝 请输入备注内容，直接回复此消息。", null);
            }
            case "bill_del" -> new CallbackResult(deleteBill(targetId), null);
            case "rule_del" -> new CallbackResult(deleteRule(targetId), null);
            case "category_del" -> new CallbackResult(deleteCategory(targetId), null);
            case "scheduled" -> new CallbackResult(buildScheduledDetails(targetId), buildScheduledMarkup(targetId));
            case "scheduled_toggle" -> {
                scheduledBillService.toggleEnabled(targetId);
                yield new CallbackResult(buildScheduledDetails(targetId), buildScheduledMarkup(targetId));
            }
            case "scheduled_run" -> {
                scheduledBillService.executeNow(targetId);
                yield new CallbackResult("✅ 已手动执行，账单已生成\n\n" + buildScheduledDetails(targetId),
                        buildScheduledMarkup(targetId));
            }
            case "scheduled_del" -> new CallbackResult(deleteScheduled(targetId), null);
            case "bill_rule" -> createRuleFromBill(chatId, targetId);
            case "help_rule" -> showRecentBillsForRule();
            case "help_budget" -> showBudgetMenu();
            case "help_budget_set" -> setBudgetAndSummary(targetId);
            case "help_month" -> showMonthMenu("month");
            case "help_month_detail" -> showMonthMenu("month_detail");
            case "help_date" -> showDateMenu();
            case "help_scheduled" -> {
                var view = scheduledWizardProcessor.start(chatId);
                yield new CallbackResult(view.text(), view.markup());
            }
            case "scheduled_cat", "scheduled_cat_pick", "scheduled_freq", "scheduled_day",
                    "scheduled_month", "scheduled_confirm", "scheduled_cancel" -> {
                var view = scheduledWizardProcessor.handleCallback(chatId, parts);
                yield new CallbackResult(view.text(), view.markup());
            }
            case "help_default_category" -> showCategoriesForDefault();
            case "help_set_default_category" -> setDefaultCategory(targetId);
            case "help_exec" -> handleHelpExec(parts);
            case "year_view" -> handleYearView(parts);
            default -> throw new Log4mException("未知操作类型: " + prefix);
        };
    }

    private CallbackResult showRecentBillsForRule() {
        List<Bill> bills = billService.lambdaQuery()
                .orderByDesc(Bill::getBillDate)
                .orderByDesc(Bill::getBillId)
                .last("limit 15").list();
        InlineKeyboardMarkup markup = new InlineKeyboardMarkup();
        for (Bill b : bills) {
            String label = String.format("%s ¥%s %s %s",
                    b.getBillDate(),
                    b.getAmount().stripTrailingZeros().toPlainString(),
                    StrUtil.nullToEmpty(b.getNote()),
                    StrUtil.nullToEmpty(b.getCategoryName()));
            InlineKeyboardButton button = new InlineKeyboardButton(label).callbackData("bill_rule::" + b.getBillId());
            markup.addRow(button);
        }
        return new CallbackResult("请选择一条账单生成规则", markup);
    }

    private CallbackResult createRuleFromBill(Long chatId, String billId) {
        Bill bill = billService.getOptById(billId).orElseThrow();
        Long billIdLong = Long.valueOf(billId);
        ruleKeywordSessionManager.startKeywordInput(chatId, billIdLong);

        String suggestion = BillService.deriveKeyword(bill);
        if (StrUtil.isBlank(suggestion)) {
            suggestion = "规则" + bill.getBillId();
        }

        return new CallbackResult(
            "📝 请输入规则关键词\n\n建议关键词: " + suggestion + "\n\n直接回复此消息，输入您想要的关键词。",
            null
        );
    }

    private CallbackResult showBudgetMenu() {
        InlineKeyboardMarkup markup = new InlineKeyboardMarkup();
        String[] options = {"1000", "1500", "2000", "2500", "3000", "4000", "5000"};
        for (String opt : options) {
            InlineKeyboardButton btn = new InlineKeyboardButton("¥" + opt).callbackData("help_budget_set::" + opt);
            markup.addRow(btn);
        }
        String text = "请选择预算金额\n或发送指令：/budget/{金额}";
        return new CallbackResult(text, markup);
    }

    private CallbackResult setBudgetAndSummary(String amountStr) {
        try {
            BigDecimal amount = new BigDecimal(amountStr);
            Account acct = accountService.getOrCreateDefaultAccount();
            acct.setBudget(amount).updateById();

            String currentMonth = MoneyUtil.getMonth(LocalDate.now());
            BigDecimal monthAmount = billService.getAmountByMonth(currentMonth);
            String text = formatBudgetSummary("✅ 预算设置成功", monthAmount, amount);
            return new CallbackResult(text, showBudgetMenu().markup());
        } catch (Exception e) {
            return new CallbackResult("请输入正确的金额，例如：/budget/2000", showBudgetMenu().markup());
        }
    }

    private CallbackResult showMonthMenu(String type) {
        InlineKeyboardMarkup markup = new InlineKeyboardMarkup();
        LocalDate now = LocalDate.now();
        DateTimeFormatter dispFmt = DateTimeFormatter.ofPattern("yyyy-MM");
        for (int i = 0; i < 12; i++) {
            LocalDate d = now.minusMonths(i);
            String label = d.format(dispFmt);
            String value = MoneyUtil.getMonth(d);
            InlineKeyboardButton btn = new InlineKeyboardButton(label)
                    .callbackData("help_exec::" + type + "::" + value);
            markup.addRow(btn);
        }
        String text = "请选择月份";
        return new CallbackResult(text, markup);
    }

    private CallbackResult showDateMenu() {
        InlineKeyboardMarkup markup = new InlineKeyboardMarkup();
        LocalDate now = LocalDate.now();
        DateTimeFormatter dispFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        for (int i = 0; i < 14; i++) {
            LocalDate d = now.minusDays(i);
            String label = d.format(dispFmt);
            InlineKeyboardButton btn = new InlineKeyboardButton(label)
                    .callbackData("help_exec::date::" + label);
            markup.addRow(btn);
        }
        String text = "请选择日期";
        return new CallbackResult(text, markup);
    }

    private CallbackResult showCategoriesForDefault() {
        InlineKeyboardMarkup markup = new InlineKeyboardMarkup();
        List<Category> categories = categoryService.lambdaQuery().list();
        for (Category c : categories) {
            String name = Optional.ofNullable(c.getCategoryName()).orElse("未命名");
            InlineKeyboardButton btn = new InlineKeyboardButton(name)
                    .callbackData("help_set_default_category::" + c.getCategoryId());
            markup.addRow(btn);
        }
        return new CallbackResult("请选择要设置为默认的分类", markup);
    }

    private CallbackResult setDefaultCategory(String categoryId) {
        Category category = categoryService.getOptById(categoryId).orElseThrow();
        category.setIsDefault(true).updateById();
        return new CallbackResult("✅ 默认分类设置成功：" + category.getCategoryName(), showCategoriesForDefault().markup());
    }

    private CallbackResult handleHelpExec(String[] parts) {
        String commandName = parts.length > 1 ? parts[1] : "";
        String param = parts.length > 2 ? parts[2] : "";
        BillCommand.QueryView view = billCommand.buildQueryView(Command.getByCommand(commandName), param);
        return new CallbackResult(view.text(), view.markup());
    }

    private CallbackResult handleYearView(String[] parts) {
        if (parts.length < 3) {
            throw new Log4mException("Invalid year view format");
        }
        BillCommand.QueryView view = billCommand.buildYearView(Integer.parseInt(parts[1]), parts[2]);
        return new CallbackResult(view.text(), view.markup());
    }

    private record CallbackResult(String text, InlineKeyboardMarkup markup) {}

}
