package com.lge.winx.biz.measure.nodemeasure.application.dto;

import java.time.LocalDate;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Task Plan 계획일 연동용 스냅샷 (action, startDate, endDate, trackingId).
 * prev/current 비교 시 사용. remarks는 plan에서는 받지 않음.
 */
@Getter
@Setter
@NoArgsConstructor
public class TaskPlanDateSnapshot {

    private Long taskPlanId;
    private String action;
    private LocalDate startDate;
    private LocalDate endDate;
    private Integer trackingId;
}
