package com.tony.log4m.bots.commands;

import com.pengrad.telegrambot.model.request.InlineKeyboardButton;
import com.pengrad.telegrambot.model.request.InlineKeyboardMarkup;
import com.pengrad.telegrambot.request.SendMessage;
import com.tony.log4m.bots.enums.Command;
import com.tony.log4m.models.entity.ScheduledBill;
import com.tony.log4m.service.ScheduledBillService;
import com.tony.log4m.utils.MoneyUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

/**
 * 定时记账命令
 *
 * @author Tony
 * @since 2025-11-04
 */
@Component
@RequiredArgsConstructor
public class ScheduledCommand implements CommandStrategy {

    private final ScheduledBillService scheduledBillService;

    @Override
    public SendMessage execute(Command command, String param, Long chatId) {
        return getScheduledListMessage(chatId);
    }

    /**
     * 定时记账列表（每个任务一个按钮，点击进入详情可启停/立即执行/删除）
     */
    private SendMessage getScheduledListMessage(Long chatId) {
        List<ScheduledBill> jobs = scheduledBillService.lambdaQuery()
                .orderByAsc(ScheduledBill::getEnabled)
                .orderByAsc(ScheduledBill::getExecuteTime)
                .orderByAsc(ScheduledBill::getScheduledBillId)
                .list();

        StringBuilder text = new StringBuilder();
        if (jobs.isEmpty()) {
            text.append("暂无定时记账\n")
                    .append("点击下方按钮添加，支持每天/工作日/每周/每月，到点自动记账并推送本 bot");
        } else {
            text.append("⏰ 定时记账（共").append(jobs.size()).append("条）\n")
                    .append("点击任务可查看详情、启停、立即执行或删除\n")
                    .append("——————————————\n");
            int i = 1;
            LocalDate today = LocalDate.now();
            for (ScheduledBill job : jobs) {
                String statusIcon = Boolean.TRUE.equals(job.getEnabled()) ? "✅" : "⛔";
                LocalDate next = ScheduledBillService.calcNextExecuteDate(job, today);
                text.append(i++).append(". ")
                        .append(statusIcon).append(" ")
                        .append(job.getName()).append("  ¥").append(MoneyUtil.formatBigDecimal(job.getAmount()))
                        .append("\n")
                        .append("    ").append(ScheduledBillService.describeFrequency(job))
                        .append(" ").append(job.getExecuteTime());
                if (Boolean.TRUE.equals(job.getEnabled()) && next != null) {
                    text.append("  下次:").append(next);
                }
                text.append("\n");
            }
        }

        SendMessage message = new SendMessage(chatId, text.toString());
        InlineKeyboardMarkup markup = new InlineKeyboardMarkup();
        jobs.forEach(job -> {
            String icon = Boolean.TRUE.equals(job.getEnabled()) ? "" : "⛔";
            markup.addRow(new InlineKeyboardButton(icon + job.getName())
                    .callbackData("scheduled::" + job.getScheduledBillId()));
        });
        markup.addRow(new InlineKeyboardButton("➕ 添加定时记账").callbackData("help_scheduled::start"));
        message.replyMarkup(markup);
        return message;
    }

}
