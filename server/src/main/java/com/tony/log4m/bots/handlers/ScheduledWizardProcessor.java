package com.tony.log4m.bots.handlers;

import com.pengrad.telegrambot.model.request.InlineKeyboardButton;
import com.pengrad.telegrambot.model.request.InlineKeyboardMarkup;
import com.pengrad.telegrambot.request.SendMessage;
import com.tony.log4m.bots.core.ScheduledSessionManager;
import com.tony.log4m.bots.core.ScheduledSessionManager.Step;
import com.tony.log4m.bots.core.ScheduledSessionManager.Wizard;
import com.tony.log4m.enums.FrequencyType;
import com.tony.log4m.enums.TransactionType;
import com.tony.log4m.exception.Log4mException;
import com.tony.log4m.models.entity.Category;
import com.tony.log4m.models.entity.ScheduledBill;
import com.tony.log4m.service.CategoryService;
import com.tony.log4m.service.ScheduledBillService;
import com.tony.log4m.utils.MoneyUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 定时记账添加向导：按步骤点击/输入完成创建。
 * 文本步骤（名称/金额/时间）由 MessageProcessor 委托 handleText；
 * 按钮步骤（分类/频率/日期/确认）由 CallbackProcessor 委托 handleCallback。
 */
@Component
@RequiredArgsConstructor
public class ScheduledWizardProcessor {

    private final ScheduledSessionManager sessionManager;
    private final CategoryService categoryService;
    private final ScheduledBillService scheduledBillService;

    private static final int CAT_PAGE_SIZE = 12;

    /**
     * 回调处理结果：文本 + 键盘（markup 为 null 时回调处理器回退默认键盘）
     */
    public record CallbackView(String text, InlineKeyboardMarkup markup) {
    }

    /**
     * 开始向导
     */
    public CallbackView start(Long chatId) {
        sessionManager.start(chatId);
        Wizard w = sessionManager.get(chatId);
        w.setStep(Step.NAME);
        return new CallbackView(prompt(w), null);
    }

    /**
     * 文本步骤：名称 / 金额 / 时间
     */
    public SendMessage handleText(Long chatId, String text) {
        Wizard w = sessionManager.get(chatId);
        if (w == null) {
            return null;
        }
        switch (w.getStep()) {
            case NAME -> {
                String name = text.trim();
                if (name.isEmpty()) {
                    return sendMessage(chatId, "❌ 名称不能为空，请重新输入", null);
                }
                w.setName(name);
                w.setStep(Step.AMOUNT);
                return sendMessage(chatId, prompt(w), null);
            }
            case AMOUNT -> {
                String v = text.trim();
                TransactionType type = TransactionType.EXPENSE;
                if (v.startsWith("+")) {
                    type = TransactionType.INCOME;
                    v = v.substring(1);
                }
                try {
                    BigDecimal amount = new BigDecimal(v);
                    if (amount.compareTo(BigDecimal.ZERO) <= 0) {
                        throw new NumberFormatException();
                    }
                    w.setAmount(amount);
                    w.setTransactionType(type);
                } catch (Exception e) {
                    return sendMessage(chatId, "❌ 金额无效，请输入大于0的数字（前加 + 表示收入）", null);
                }
                w.setStep(Step.CATEGORY);
                return sendMessage(chatId, prompt(w), categoryKeyboard(1));
            }
            case TIME -> {
                String time = normalizeTime(text.trim());
                if (time == null) {
                    return sendMessage(chatId, "❌ 时间格式应为 HH:mm，例如 09:00", null);
                }
                w.setExecuteTime(time);
                w.setStep(Step.CONFIRM);
                return sendMessage(chatId, prompt(w), confirmKeyboard());
            }
            default -> {
                // 当前步骤应点击按钮选择
                return sendMessage(chatId, "❗ 这一步请点击下方按钮选择，无需输入文字", null);
            }
        }
    }

    /**
     * 按钮步骤：分类翻页/选择、频率、日期、确认、取消
     */
    public CallbackView handleCallback(Long chatId, String[] parts) {
        String prefix = parts[0];
        String arg = parts.length > 1 ? parts[1] : "";
        Wizard w = sessionManager.get(chatId);

        return switch (prefix) {
            case "scheduled_cat" -> {
                requireStep(w, Step.CATEGORY);
                yield new CallbackView(prompt(w), categoryKeyboard(Integer.parseInt(arg)));
            }
            case "scheduled_cat_pick" -> {
                requireStep(w, Step.CATEGORY);
                Category category = categoryService.getOptById(arg)
                        .orElseThrow(() -> new Log4mException("分类不存在"));
                w.setCategoryId(category.getCategoryId());
                w.setStep(Step.FREQUENCY);
                yield new CallbackView(prompt(w), frequencyKeyboard());
            }
            case "scheduled_freq" -> {
                requireStep(w, Step.FREQUENCY);
                FrequencyType frequency = FrequencyType.valueOf(arg);
                w.setFrequencyType(frequency);
                switch (frequency) {
                    case WEEKLY -> w.setStep(Step.DAY_PARAM);
                    case MONTHLY -> w.setStep(Step.MONTH_PARAM);
                    default -> w.setStep(Step.TIME);
                }
                yield new CallbackView(prompt(w), stepMarkup(w));
            }
            case "scheduled_day" -> {
                requireStep(w, Step.DAY_PARAM);
                w.setDayOfWeek(Integer.parseInt(arg));
                w.setStep(Step.TIME);
                yield new CallbackView(prompt(w), null);
            }
            case "scheduled_month" -> {
                requireStep(w, Step.MONTH_PARAM);
                w.setDayOfMonth(Integer.parseInt(arg));
                w.setStep(Step.TIME);
                yield new CallbackView(prompt(w), null);
            }
            case "scheduled_confirm" -> {
                requireStep(w, Step.CONFIRM);
                ScheduledBill job = toJob(w);
                job.insert();
                sessionManager.remove(chatId);
                // 回调数据不含 "::"，markup 为 null 会触发默认键盘的格式校验异常，必须显式给空键盘
                yield new CallbackView("✅ 定时记账已创建\n\n" + scheduledBillService.buildBotDetails(job)
                        + "\n\n发送 /scheduled 查看和管理", new InlineKeyboardMarkup());
            }
            case "scheduled_cancel" -> {
                sessionManager.remove(chatId);
                yield new CallbackView("❌ 已取消添加。发送 /scheduled 查看列表，或从 /help 重新开始", new InlineKeyboardMarkup());
            }
            default -> throw new Log4mException("未知操作类型: " + prefix);
        };
    }

    // ==================== 内部 ====================

    private void requireStep(Wizard w, Step expected) {
        if (w == null) {
            throw new Log4mException("会话已过期，请从 /help 重新开始添加");
        }
        if (w.getStep() != expected) {
            throw new Log4mException("当前步骤不符，请从 /help 重新开始添加");
        }
    }

    private ScheduledBill toJob(Wizard w) {
        return ScheduledBill.builder()
                .name(w.getName())
                .transactionType(w.getTransactionType())
                .amount(w.getAmount())
                .categoryId(w.getCategoryId())
                .frequencyType(w.getFrequencyType())
                .dayOfWeek(w.getDayOfWeek())
                .dayOfMonth(w.getDayOfMonth())
                .executeTime(w.getExecuteTime())
                .enabled(true)
                .build();
    }

    private String prompt(Wizard w) {
        return switch (w.getStep()) {
            case NAME -> "📝 添加定时记账（第1步/共" + totalSteps(w) + "步）\n请输入任务名称，例如：每月房租";
            case AMOUNT -> "（第2步）请输入金额，前加 + 表示收入\n例如：7 或 +5000";
            case CATEGORY -> "（第3步）请选择分类：";
            case FREQUENCY -> "（第4步）请选择执行频率：";
            case DAY_PARAM -> "（第5步）请选择每周几：";
            case MONTH_PARAM -> "（第5步）请选择每月几号：";
            case TIME -> "（第" + (w.getFrequencyType() == FrequencyType.WEEKLY
                    || w.getFrequencyType() == FrequencyType.MONTHLY ? 6 : 5)
                    + "步）请输入执行时间，格式 HH:mm\n例如：09:00";
            case CONFIRM -> "（最后一步）请确认定时记账信息：\n\n" + scheduledBillService.buildBotDetails(toJob(w))
                    + "\n点击下方按钮确认或取消";
        };
    }

    private int totalSteps(Wizard w) {
        return w.getFrequencyType() == FrequencyType.WEEKLY
                || w.getFrequencyType() == FrequencyType.MONTHLY ? 7 : 6;
    }

    private InlineKeyboardMarkup stepMarkup(Wizard w) {
        return switch (w.getStep()) {
            case DAY_PARAM -> dayKeyboard();
            case MONTH_PARAM -> monthKeyboard();
            default -> null;
        };
    }

    private InlineKeyboardMarkup frequencyKeyboard() {
        InlineKeyboardMarkup markup = new InlineKeyboardMarkup();
        markup.addRow(
                new InlineKeyboardButton("每天").callbackData("scheduled_freq::DAILY"),
                new InlineKeyboardButton("工作日").callbackData("scheduled_freq::WORKDAYS")
        );
        markup.addRow(
                new InlineKeyboardButton("每周").callbackData("scheduled_freq::WEEKLY"),
                new InlineKeyboardButton("每月").callbackData("scheduled_freq::MONTHLY")
        );
        return markup;
    }

    private InlineKeyboardMarkup dayKeyboard() {
        String[] names = {"周一", "周二", "周三", "周四", "周五", "周六", "周日"};
        InlineKeyboardButton[] buttons = new InlineKeyboardButton[names.length];
        for (int i = 0; i < names.length; i++) {
            buttons[i] = new InlineKeyboardButton(names[i]).callbackData("scheduled_day::" + (i + 1));
        }
        InlineKeyboardMarkup markup = new InlineKeyboardMarkup();
        markup.addRow(buttons);
        return markup;
    }

    private InlineKeyboardMarkup monthKeyboard() {
        InlineKeyboardMarkup markup = new InlineKeyboardMarkup();
        List<InlineKeyboardButton> row = new ArrayList<>();
        for (int day = 1; day <= 31; day++) {
            row.add(new InlineKeyboardButton(String.valueOf(day)).callbackData("scheduled_month::" + day));
            if (row.size() == 8) {
                markup.addRow(row.toArray(new InlineKeyboardButton[0]));
                row = new ArrayList<>();
            }
        }
        if (!row.isEmpty()) {
            markup.addRow(row.toArray(new InlineKeyboardButton[0]));
        }
        return markup;
    }

    private InlineKeyboardMarkup confirmKeyboard() {
        InlineKeyboardMarkup markup = new InlineKeyboardMarkup();
        markup.addRow(
                new InlineKeyboardButton("✅ 创建").callbackData("scheduled_confirm"),
                new InlineKeyboardButton("❌ 取消").callbackData("scheduled_cancel")
        );
        return markup;
    }

    private InlineKeyboardMarkup categoryKeyboard(int page) {
        List<Category> categories = categoryService.lambdaQuery()
                .orderByAsc(Category::getCategoryId)
                .list();
        int pages = Math.max(1, (categories.size() + CAT_PAGE_SIZE - 1) / CAT_PAGE_SIZE);
        page = Math.min(Math.max(page, 1), pages);

        InlineKeyboardMarkup markup = new InlineKeyboardMarkup();
        List<Category> slice = categories.subList((page - 1) * CAT_PAGE_SIZE,
                Math.min(page * CAT_PAGE_SIZE, categories.size()));
        List<InlineKeyboardButton> row = new ArrayList<>();
        for (Category category : slice) {
            row.add(new InlineKeyboardButton(category.getCategoryName())
                    .callbackData("scheduled_cat_pick::" + category.getCategoryId()));
            if (row.size() == 3) {
                markup.addRow(row.toArray(new InlineKeyboardButton[0]));
                row = new ArrayList<>();
            }
        }
        if (!row.isEmpty()) {
            markup.addRow(row.toArray(new InlineKeyboardButton[0]));
        }
        if (pages > 1) {
            List<InlineKeyboardButton> nav = new ArrayList<>();
            if (page > 1) {
                nav.add(new InlineKeyboardButton("◀️ 上一页").callbackData("scheduled_cat::" + (page - 1)));
            }
            nav.add(new InlineKeyboardButton(page + "/" + pages).callbackData("scheduled_cat::" + page));
            if (page < pages) {
                nav.add(new InlineKeyboardButton("下一页 ▶️").callbackData("scheduled_cat::" + (page + 1)));
            }
            markup.addRow(nav.toArray(new InlineKeyboardButton[0]));
        }
        return markup;
    }

    private String normalizeTime(String value) {
        if (!value.matches("^\\d{1,2}:\\d{2}$")) {
            return null;
        }
        String[] segs = value.split(":");
        int hour = Integer.parseInt(segs[0]);
        int minute = Integer.parseInt(segs[1]);
        if (hour > 23 || minute > 59) {
            return null;
        }
        return String.format("%02d:%02d", hour, minute);
    }

    private SendMessage sendMessage(Long chatId, String text, InlineKeyboardMarkup markup) {
        SendMessage message = new SendMessage(chatId, text);
        if (markup != null) {
            message.replyMarkup(markup);
        }
        return message;
    }

}
