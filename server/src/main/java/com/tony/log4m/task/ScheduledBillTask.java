package com.tony.log4m.task;

import com.tony.log4m.service.ScheduledBillService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 定时记账任务
 *
 * @author Tony
 * @since 2025-11-02
 */
@Component
@RequiredArgsConstructor
public class ScheduledBillTask {

    private final ScheduledBillService scheduledBillService;

    /**
     * 每分钟检查一次到点的定时记账
     */
    @Scheduled(cron = "0 * * * * *")
    public void checkDueJobs() {
        scheduledBillService.executeDueJobs();
    }

}
