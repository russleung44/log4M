package com.tony.log4m.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.model.request.InlineKeyboardMarkup;
import com.pengrad.telegrambot.request.SendMessage;
import com.pengrad.telegrambot.response.BaseResponse;
import com.tony.log4m.bots.core.BotUtil;
import com.tony.log4m.bots.core.MoneyBot;
import com.tony.log4m.convert.CategoryConvert;
import com.tony.log4m.enums.FrequencyType;
import com.tony.log4m.exception.Log4mException;
import com.tony.log4m.mapper.ScheduledBillMapper;
import com.tony.log4m.models.entity.Bill;
import com.tony.log4m.models.entity.ScheduledBill;
import com.tony.log4m.models.entity.User;
import com.tony.log4m.utils.CommonUtil;
import com.tony.log4m.utils.MoneyUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * 定时记账
 *
 * @author Tony
 * @since 2025-11-02
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ScheduledBillService extends ServiceImpl<ScheduledBillMapper, ScheduledBill> {

    private final CategoryService categoryService;
    private final AccountService accountService;
    private final BillService billService;
    private final UserService userService;

    // ========== 定时执行 ==========

    /**
     * 执行所有到点的定时记账，由定时任务每分钟调用
     */
    public void executeDueJobs() {
        LocalDate today = LocalDate.now();
        List<ScheduledBill> jobs = this.lambdaQuery().eq(ScheduledBill::getEnabled, true).list();
        for (ScheduledBill job : jobs) {
            if (!isDueToday(job, today) || !isTimeReached(job)) {
                continue;
            }
            try {
                Bill bill = execute(job, today);
                log.info("定时记账[{}]已生成账单：{}", job.getName(), bill.getBillId());
            } catch (Exception e) {
                log.error("定时记账[{}]执行失败", job.getName(), e);
            }
        }
    }

    /**
     * 立即执行一次定时记账（手动触发）
     */
    public Bill executeNow(Serializable id) {
        ScheduledBill job = getById(id);
        return execute(job, LocalDate.now());
    }

    private Bill execute(ScheduledBill job, LocalDate executeDate) {
        Bill bill = buildBill(job, executeDate);
        bill.insert();
        job.setLastExecuteDate(executeDate);
        job.updateById();
        notifyBillCreated(job, bill);
        return bill;
    }

    /**
     * 定时记账执行后给所有 bot 用户推送账单消息（推送失败不影响记账）
     */
    private void notifyBillCreated(ScheduledBill job, Bill bill) {
        try {
            TelegramBot bot = MoneyBot.getBot();
            List<User> users = userService.listAll();
            if (bot == null || users.isEmpty()) {
                return;
            }
            String text = "⏰ 定时记账[" + job.getName() + "]\n"
                    + BotUtil.getBillFormatted(bill, accountService.getBudget(),
                            billService.getAmountByMonth(bill.getBillMonth()));
            InlineKeyboardMarkup markup = BotUtil.buildKeyboardMarkup("bill::" + bill.getBillId());
            for (User user : users) {
                try {
                    BaseResponse response = bot.execute(new SendMessage(user.getTgUserId(), text).replyMarkup(markup));
                    if (!response.isOk()) {
                        log.warn("定时记账[{}]通知用户{}失败：{}", job.getName(), user.getTgUserId(), response.errorCode());
                    }
                } catch (Exception e) {
                    log.warn("定时记账[{}]通知用户{}异常", job.getName(), user.getTgUserId(), e);
                }
            }
        } catch (Exception e) {
            log.warn("定时记账[{}]通知发送失败", job.getName(), e);
        }
    }

    private Bill buildBill(ScheduledBill job, LocalDate billDate) {
        Bill bill = Bill.builder()
                .billDate(billDate)
                .billMonth(MoneyUtil.getMonth(billDate))
                .transactionType(job.getTransactionType())
                .amount(job.getAmount())
                .note(StrUtil.nullToEmpty(job.getNote()))
                .build();

        if (CommonUtil.isNotZero(job.getCategoryId())) {
            categoryService.getOptById(job.getCategoryId())
                    .ifPresent(c -> CategoryConvert.INSTANCE.updateBill(bill, c));
        }

        if (CommonUtil.isNotZero(job.getAccountId())) {
            bill.setAccountId(job.getAccountId());
        } else {
            bill.setAccountId(accountService.getOrCreateDefaultAccount().getAccountId());
        }
        return bill;
    }

    /**
     * 今天是否到达执行日
     */
    private static boolean isDueToday(ScheduledBill job, LocalDate today) {
        if (today.equals(job.getLastExecuteDate())) {
            return false;
        }
        return switch (job.getFrequencyType()) {
            case DAILY -> true;
            case WORKDAYS -> today.getDayOfWeek().getValue() <= 5;
            case WEEKLY -> job.getDayOfWeek() != null
                    && job.getDayOfWeek().equals(today.getDayOfWeek().getValue());
            case MONTHLY -> job.getDayOfMonth() != null && job.getDayOfMonth() > 0
                    && today.getDayOfMonth() == Math.min(job.getDayOfMonth(), today.lengthOfMonth());
            case null -> false;
        };
    }

    /**
     * 当前时间是否已到执行时间
     */
    private static boolean isTimeReached(ScheduledBill job) {
        try {
            return !LocalTime.now().isBefore(LocalTime.parse(job.getExecuteTime()));
        } catch (Exception e) {
            log.warn("定时记账[{}]执行时间格式异常：{}", job.getName(), job.getExecuteTime());
            return false;
        }
    }

    private static final String[] WEEKDAY_NAMES = {"一", "二", "三", "四", "五", "六", "日"};

    /**
     * bot 消息用的任务详情文本
     */
    public String buildBotDetails(ScheduledBill job) {
        LocalDate next = calcNextExecuteDate(job, LocalDate.now());

        String template = """
                ⏰ {}
                ---------
                状态:        {}
                频率:        {}
                时间:        {}
                金额:        {} {}
                分类:        {}
                备注:        {}
                最近执行:    {}
                下次执行:    {}
                """;

        return StrUtil.format(
                template,
                job.getName(),
                Boolean.TRUE.equals(job.getEnabled()) ? "✅ 启用中" : "⛔ 已停用",
                describeFrequency(job),
                job.getExecuteTime(),
                MoneyUtil.formatBigDecimal(job.getAmount()),
                job.getTransactionType().getType(),
                categoryService.getCategoryName(job.getCategoryId()),
                StrUtil.nullToEmpty(job.getNote()),
                job.getLastExecuteDate() == null ? "—" : job.getLastExecuteDate(),
                Boolean.TRUE.equals(job.getEnabled()) && next != null ? next : "—"
        );
    }

    /**
     * 频率的中文描述（bot 消息展示用）
     */
    public static String describeFrequency(ScheduledBill job) {
        return switch (job.getFrequencyType()) {
            case DAILY -> "每天";
            case WORKDAYS -> "工作日";
            case WEEKLY -> "每周" + (job.getDayOfWeek() != null && job.getDayOfWeek() >= 1 && job.getDayOfWeek() <= 7
                    ? WEEKDAY_NAMES[job.getDayOfWeek() - 1] : "");
            case MONTHLY -> "每月" + job.getDayOfMonth() + "号";
            case null -> "-";
        };
    }

    /**
     * 计算下次执行日期（查询展示用）
     */
    public static LocalDate calcNextExecuteDate(ScheduledBill job, LocalDate today) {
        if (job.getFrequencyType() == null) {
            return null;
        }
        boolean executedToday = today.equals(job.getLastExecuteDate());
        return switch (job.getFrequencyType()) {
            case DAILY -> executedToday ? today.plusDays(1) : today;
            case WORKDAYS -> {
                boolean weekday = today.getDayOfWeek().getValue() <= 5;
                LocalDate next = !weekday || executedToday ? today.plusDays(1) : today;
                while (next.getDayOfWeek().getValue() > 5) {
                    next = next.plusDays(1);
                }
                yield next;
            }
            case WEEKLY -> {
                if (job.getDayOfWeek() == null || job.getDayOfWeek() < 1 || job.getDayOfWeek() > 7) {
                    yield null;
                }
                int offset = (job.getDayOfWeek() - today.getDayOfWeek().getValue() + 7) % 7;
                yield offset == 0 && executedToday ? today.plusWeeks(1) : today.plusDays(offset);
            }
            case MONTHLY -> {
                if (job.getDayOfMonth() == null || job.getDayOfMonth() < 1 || job.getDayOfMonth() > 31) {
                    yield null;
                }
                int effectiveDay = Math.min(job.getDayOfMonth(), today.lengthOfMonth());
                if (!executedToday && today.getDayOfMonth() <= effectiveDay) {
                    yield today.withDayOfMonth(effectiveDay);
                }
                LocalDate nextMonth = today.plusMonths(1);
                yield nextMonth.withDayOfMonth(Math.min(job.getDayOfMonth(), nextMonth.lengthOfMonth()));
            }
        };
    }

    // ========== 标准CRUD操作 ==========

    /**
     * 创建定时记账
     */
    public ScheduledBill create(ScheduledBill job) {
        validateFrequency(job);
        if (StrUtil.isBlank(job.getExecuteTime())) {
            job.setExecuteTime("09:00");
        }
        if (job.getEnabled() == null) {
            job.setEnabled(true);
        }
        job.insert();
        return job;
    }

    /**
     * 根据ID更新定时记账
     */
    public Boolean updateByIdWithValidation(ScheduledBill job) {
        getOptById(job.getScheduledBillId()).orElseThrow(() -> new Log4mException("定时记账不存在"));
        validateFrequency(job);
        return job.updateById();
    }

    /**
     * 启用/禁用定时记账
     */
    public Boolean toggleEnabled(Serializable id) {
        ScheduledBill job = getById(id);
        job.setEnabled(!Boolean.TRUE.equals(job.getEnabled()));
        return job.updateById();
    }

    /**
     * 根据ID删除定时记账（逻辑删除）
     */
    public Boolean deleteById(Serializable id) {
        getOptById(id).orElseThrow(() -> new Log4mException("定时记账不存在"));
        return this.removeById(id);
    }

    /**
     * 根据ID查询定时记账
     */
    public ScheduledBill getById(Serializable id) {
        return this.getOptById(id).orElseThrow(() -> new Log4mException("定时记账不存在"));
    }

    /**
     * 分页查询定时记账，并计算下次执行日期
     */
    public Page<ScheduledBill> pageQuery(int current, int size, String keyword, Boolean enabled) {
        Page<ScheduledBill> page = new Page<>(current, size);
        Page<ScheduledBill> result = this.lambdaQuery()
                .like(StrUtil.isNotBlank(keyword), ScheduledBill::getName, keyword)
                .eq(enabled != null, ScheduledBill::getEnabled, enabled)
                .orderByDesc(ScheduledBill::getCrTime)
                .page(page);
        LocalDate today = LocalDate.now();
        result.getRecords().forEach(job -> job.setNextExecuteDate(calcNextExecuteDate(job, today)));
        return result;
    }

    private static void validateFrequency(ScheduledBill job) {
        switch (job.getFrequencyType()) {
            case WEEKLY -> {
                if (job.getDayOfWeek() == null || job.getDayOfWeek() < 1 || job.getDayOfWeek() > 7) {
                    throw new Log4mException("每周执行需要选择有效的星期（1-7）");
                }
            }
            case MONTHLY -> {
                if (job.getDayOfMonth() == null || job.getDayOfMonth() < 1 || job.getDayOfMonth() > 31) {
                    throw new Log4mException("每月执行需要选择有效的日期（1-31）");
                }
            }
            default -> {
            }
        }
    }

}
