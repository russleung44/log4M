package com.tony.log4m.bots.core;

import com.tony.log4m.enums.FrequencyType;
import com.tony.log4m.enums.TransactionType;
import lombok.Data;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * 定时记账添加向导的会话状态（每 chat 一份，逐步点击/输入直至确认）
 */
@Component
public class ScheduledSessionManager {

    private final ConcurrentMap<Long, Wizard> wizards = new ConcurrentHashMap<>();

    public void start(Long chatId) {
        if (chatId != null) {
            wizards.put(chatId, new Wizard());
        }
    }

    public Wizard get(Long chatId) {
        return chatId == null ? null : wizards.get(chatId);
    }

    public void remove(Long chatId) {
        if (chatId != null) {
            wizards.remove(chatId);
        }
    }

    public boolean isAwaitingAdd(Long chatId) {
        return chatId != null && wizards.containsKey(chatId);
    }

    public enum Step {
        NAME, AMOUNT, CATEGORY, FREQUENCY, DAY_PARAM, MONTH_PARAM, TIME, CONFIRM
    }

    @Data
    public static class Wizard {
        private Step step = Step.NAME;
        private String name;
        private BigDecimal amount;
        private TransactionType transactionType = TransactionType.EXPENSE;
        private Long categoryId;
        private FrequencyType frequencyType;
        private Integer dayOfWeek;
        private Integer dayOfMonth;
        private String executeTime;
    }

}
