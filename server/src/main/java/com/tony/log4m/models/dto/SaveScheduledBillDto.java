package com.tony.log4m.models.dto;

import com.tony.log4m.enums.FrequencyType;
import com.tony.log4m.enums.TransactionType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 保存定时记账DTO（创建/更新共用）
 *
 * @author Tony
 * @since 2025-11-02
 */
@Data
public class SaveScheduledBillDto {

    @NotBlank(message = "任务名称不能为空")
    private String name;

    private Long accountId;

    @NotNull(message = "交易类型不能为空")
    private TransactionType transactionType;

    @NotNull(message = "金额不能为空")
    @DecimalMin(value = "0.01", message = "金额必须大于0")
    private BigDecimal amount;

    @NotNull(message = "分类不能为空")
    private Long categoryId;

    private String note;

    @NotNull(message = "执行频率不能为空")
    private FrequencyType frequencyType;

    private Integer dayOfWeek;

    private Integer dayOfMonth;

    @NotBlank(message = "执行时间不能为空")
    @Pattern(regexp = "^([01]\\d|2[0-3]):[0-5]\\d$", message = "执行时间格式为 HH:mm")
    private String executeTime;

    private Boolean enabled = true;

}
