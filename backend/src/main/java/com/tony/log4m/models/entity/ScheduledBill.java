package com.tony.log4m.models.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.tony.log4m.base.BaseEntity;
import com.tony.log4m.enums.FrequencyType;
import com.tony.log4m.enums.TransactionType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 定时记账
 *
 * @author Tony
 * @since 2025-11-02
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@TableName(value = "scheduled_bill", autoResultMap = true)
@EqualsAndHashCode(callSuper = true)
public class ScheduledBill extends BaseEntity<ScheduledBill> {

    @TableId
    private Long scheduledBillId;

    /**
     * 任务名称
     */
    private String name;

    private Long accountId;

    private TransactionType transactionType;

    private BigDecimal amount;

    private Long categoryId;

    /**
     * 账单备注
     */
    private String note;

    /**
     * 执行频率：每天/每周/每月
     */
    private FrequencyType frequencyType;

    /**
     * 每周几执行（1-7，周一到周日），仅 WEEKLY 有效
     */
    private Integer dayOfWeek;

    /**
     * 每月几号执行（1-31，超出月末则月末执行），仅 MONTHLY 有效
     */
    private Integer dayOfMonth;

    /**
     * 执行时间，格式 HH:mm
     */
    private String executeTime;

    /**
     * 是否启用
     */
    private Boolean enabled;

    /**
     * 最近执行日期
     */
    private LocalDate lastExecuteDate;

    /**
     * 下次执行日期（查询时计算，不落库）
     */
    @TableField(exist = false)
    private LocalDate nextExecuteDate;

}
