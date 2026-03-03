package com.lge.winx.biz.alarm.application.dto;

import lombok.Builder;
import lombok.Getter;

/**
 * 월간 제출 완료 알림 전송 명령.
 */
@Getter
@Builder
public class MonthlySubmissionAlarmNotifyCommand {

    private final Long nodeBusinessId;
    private final Long nodeMeasureId;      // Measure PK (id)
    private final String measureTrackingId; // Measure Tracking ID (예: M00001)
    private final String measureName;
    private final Integer year;            // 예: 2026
    private final Integer month;           // 예: 1~12
    private final String receiverPmoId;    // 수신자 (PMO) ID
}
