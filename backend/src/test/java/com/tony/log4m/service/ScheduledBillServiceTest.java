package com.tony.log4m.service;

import com.tony.log4m.enums.FrequencyType;
import com.tony.log4m.models.entity.ScheduledBill;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ScheduledBillServiceTest {

    private static final LocalDate MONDAY = LocalDate.of(2026, 11, 2);

    private ScheduledBill job(FrequencyType frequencyType, Integer dayOfWeek, Integer dayOfMonth, LocalDate lastExecuteDate) {
        return new ScheduledBill()
                .setFrequencyType(frequencyType)
                .setDayOfWeek(dayOfWeek)
                .setDayOfMonth(dayOfMonth)
                .setLastExecuteDate(lastExecuteDate);
    }

    @Test
    void testCalcNextExecuteDate_WhenDailyNotExecutedToday() {
        assertEquals(MONDAY, ScheduledBillService.calcNextExecuteDate(job(FrequencyType.DAILY, null, null, null), MONDAY));
    }

    @Test
    void testCalcNextExecuteDate_WhenDailyExecutedToday() {
        assertEquals(MONDAY.plusDays(1), ScheduledBillService.calcNextExecuteDate(job(FrequencyType.DAILY, null, null, MONDAY), MONDAY));
    }

    @Test
    void testCalcNextExecuteDate_WhenWeeklyTargetAheadInWeek() {
        // 周一 → 周三
        assertEquals(MONDAY.plusDays(2), ScheduledBillService.calcNextExecuteDate(job(FrequencyType.WEEKLY, 3, null, null), MONDAY));
    }

    @Test
    void testCalcNextExecuteDate_WhenWeeklyWrapsToNextWeek() {
        // 周六 → 下周一
        LocalDate saturday = MONDAY.plusDays(5);
        assertEquals(MONDAY.plusDays(7), ScheduledBillService.calcNextExecuteDate(job(FrequencyType.WEEKLY, 1, null, null), saturday));
    }

    @Test
    void testCalcNextExecuteDate_WhenWeeklyExecutedOnTargetDay() {
        // 周一已执行 → 下周一
        assertEquals(MONDAY.plusWeeks(1), ScheduledBillService.calcNextExecuteDate(job(FrequencyType.WEEKLY, 1, null, MONDAY), MONDAY));
    }

    @Test
    void testCalcNextExecuteDate_WhenMonthlyDayAheadInMonth() {
        assertEquals(LocalDate.of(2026, 11, 15), ScheduledBillService.calcNextExecuteDate(job(FrequencyType.MONTHLY, null, 15, null), LocalDate.of(2026, 11, 10)));
    }

    @Test
    void testCalcNextExecuteDate_WhenMonthlyDayPassed() {
        assertEquals(LocalDate.of(2026, 12, 15), ScheduledBillService.calcNextExecuteDate(job(FrequencyType.MONTHLY, null, 15, null), LocalDate.of(2026, 11, 20)));
    }

    @Test
    void testCalcNextExecuteDate_WhenMonthlyDayExceedsMonthEnd() {
        // 31号在11月落到月末30号
        assertEquals(LocalDate.of(2026, 11, 30), ScheduledBillService.calcNextExecuteDate(job(FrequencyType.MONTHLY, null, 31, null), LocalDate.of(2026, 11, 10)));
    }

    @Test
    void testCalcNextExecuteDate_WhenMonthlyExecutedOnMonthEnd() {
        // 11-30 已执行（配置31号）→ 12-31
        assertEquals(LocalDate.of(2026, 12, 31), ScheduledBillService.calcNextExecuteDate(job(FrequencyType.MONTHLY, null, 31, LocalDate.of(2026, 11, 30)), LocalDate.of(2026, 11, 30)));
    }

    @Test
    void testCalcNextExecuteDate_WhenWorkdaysOnWeekday() {
        assertEquals(MONDAY, ScheduledBillService.calcNextExecuteDate(job(FrequencyType.WORKDAYS, null, null, null), MONDAY));
    }

    @Test
    void testCalcNextExecuteDate_WhenWorkdaysExecutedFriday() {
        // 周五已执行 → 下周一
        LocalDate friday = LocalDate.of(2026, 11, 6);
        assertEquals(LocalDate.of(2026, 11, 9), ScheduledBillService.calcNextExecuteDate(job(FrequencyType.WORKDAYS, null, null, friday), friday));
    }

    @Test
    void testCalcNextExecuteDate_WhenWorkdaysOnWeekend() {
        // 周六/周日 → 下周一
        LocalDate saturday = LocalDate.of(2026, 11, 7);
        LocalDate sunday = LocalDate.of(2026, 11, 8);
        assertEquals(LocalDate.of(2026, 11, 9), ScheduledBillService.calcNextExecuteDate(job(FrequencyType.WORKDAYS, null, null, null), saturday));
        assertEquals(LocalDate.of(2026, 11, 9), ScheduledBillService.calcNextExecuteDate(job(FrequencyType.WORKDAYS, null, null, null), sunday));
    }

    @Test
    void testDescribeFrequency_WhenAllTypes() {
        assertEquals("每天", ScheduledBillService.describeFrequency(job(FrequencyType.DAILY, null, null, null)));
        assertEquals("工作日", ScheduledBillService.describeFrequency(job(FrequencyType.WORKDAYS, null, null, null)));
        assertEquals("每周三", ScheduledBillService.describeFrequency(job(FrequencyType.WEEKLY, 3, null, null)));
        assertEquals("每月15号", ScheduledBillService.describeFrequency(job(FrequencyType.MONTHLY, null, 15, null)));
        assertEquals("-", ScheduledBillService.describeFrequency(job(null, null, null, null)));
    }

    @Test
    void testCalcNextExecuteDate_WhenFrequencyConfigInvalid() {
        assertNull(ScheduledBillService.calcNextExecuteDate(job(null, null, null, null), MONDAY));
        assertNull(ScheduledBillService.calcNextExecuteDate(job(FrequencyType.WEEKLY, 9, null, null), MONDAY));
        assertNull(ScheduledBillService.calcNextExecuteDate(job(FrequencyType.MONTHLY, null, 0, null), MONDAY));
    }

}
