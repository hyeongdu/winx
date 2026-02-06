package com.lge.winx.biz.measure.approval.application.dto;

import com.lge.winx.common.enums.MeasureLevelCode;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 레벨상향 승인 요청 공통 명령. 상향 목표 레벨(IL1~IL4) 기준. */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LevelUpApprovalRequestCommand {

    private Long measureId;
    private String comment;
    /** 상향 목표 레벨 (IL1=00→01, IL2=01→02, IL3=02→03, IL4=03→04) */
    private MeasureLevelCode toLevelCode;
}
