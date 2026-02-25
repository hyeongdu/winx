package com.lge.winx.biz.alarm.application.dto;

import lombok.Builder;
import lombok.Getter;

/**
 * Task 완료 알림 전송 명령.
 */
@Getter
@Builder
public class TaskCompleteAlarmNotifyCommand {

    private final Long nodeBusinessId;
    private final Long nodeMeasureId;     // Measure PK (id)
    private final String measureTrackingId;      // Measure Tracking ID (예: M00001)
    private final String measureName;
    private final String taskName;
    private final String controllerId;         // 수신자 (Controller) ID
    private final String measureOwnerId;      // 수신자 (Measure Owner) ID
}

