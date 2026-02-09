package com.lge.winx.biz.measure.approval.application.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 레벨상향 승인 요청 공통 명령. 요청 시점 레벨(from) 기준, 내부에서 목표 레벨(to) 유도. */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LevelUpApprovalRequestCommand {

    private Long measureId;
    private String comment;
    /** measure_approval.measure_level_code (요청 시점 레벨 코드. 00~03) */
    private String fromMeasureLevelCode;
}
