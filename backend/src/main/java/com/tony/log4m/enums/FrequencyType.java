package com.tony.log4m.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 定时记账执行频率
 *
 * @author Tony
 * @since 2025-11-02
 */
@Getter
@AllArgsConstructor
public enum FrequencyType {

    DAILY("每天"),
    WORKDAYS("每个工作日"),
    WEEKLY("每周"),
    MONTHLY("每月"),

    ;

    private final String desc;

}
