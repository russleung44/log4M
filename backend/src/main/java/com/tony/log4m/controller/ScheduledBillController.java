package com.tony.log4m.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tony.log4m.models.dto.SaveScheduledBillDto;
import com.tony.log4m.models.entity.Bill;
import com.tony.log4m.models.entity.ScheduledBill;
import com.tony.log4m.models.vo.ResultVO;
import com.tony.log4m.service.ScheduledBillService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 定时记账管理Controller
 *
 * @author Tony
 * @since 2025-11-02
 */
@RestController
@RequestMapping("/api/scheduled-bills")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class ScheduledBillController {

    private final ScheduledBillService scheduledBillService;

    /**
     * 分页查询定时记账
     */
    @GetMapping
    public ResultVO<Page<ScheduledBill>> pageQuery(
            @RequestParam(defaultValue = "1") int current,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Boolean enabled
    ) {
        return ResultVO.success(scheduledBillService.pageQuery(current, size, keyword, enabled));
    }

    /**
     * 根据ID获取定时记账
     */
    @GetMapping("/{id}")
    public ResultVO<ScheduledBill> getById(@PathVariable Long id) {
        return ResultVO.success(scheduledBillService.getById(id));
    }

    /**
     * 创建定时记账
     */
    @PostMapping
    public ResultVO<ScheduledBill> create(@Valid @RequestBody SaveScheduledBillDto dto) {
        ScheduledBill job = fromDto(dto);
        return ResultVO.success(scheduledBillService.create(job));
    }

    /**
     * 更新定时记账
     */
    @PutMapping("/{id}")
    public ResultVO<Boolean> update(@PathVariable Long id, @Valid @RequestBody SaveScheduledBillDto dto) {
        ScheduledBill job = fromDto(dto);
        job.setScheduledBillId(id);
        return ResultVO.success(scheduledBillService.updateByIdWithValidation(job));
    }

    /**
     * 删除定时记账
     */
    @DeleteMapping("/{id}")
    public ResultVO<Boolean> delete(@PathVariable Long id) {
        return ResultVO.success(scheduledBillService.deleteById(id));
    }

    /**
     * 启用/禁用定时记账
     */
    @PutMapping("/{id}/toggle")
    public ResultVO<Boolean> toggle(@PathVariable Long id) {
        return ResultVO.success(scheduledBillService.toggleEnabled(id));
    }

    /**
     * 立即执行一次
     */
    @PostMapping("/{id}/execute")
    public ResultVO<Bill> executeNow(@PathVariable Long id) {
        return ResultVO.success(scheduledBillService.executeNow(id));
    }

    private static ScheduledBill fromDto(SaveScheduledBillDto dto) {
        return ScheduledBill.builder()
                .name(dto.getName())
                .accountId(dto.getAccountId())
                .transactionType(dto.getTransactionType())
                .amount(dto.getAmount())
                .categoryId(dto.getCategoryId())
                .note(dto.getNote())
                .frequencyType(dto.getFrequencyType())
                .dayOfWeek(dto.getDayOfWeek())
                .dayOfMonth(dto.getDayOfMonth())
                .executeTime(dto.getExecuteTime())
                .enabled(dto.getEnabled())
                .build();
    }

}
