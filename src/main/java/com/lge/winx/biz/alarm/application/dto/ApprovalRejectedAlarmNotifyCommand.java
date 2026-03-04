package com.lge.winx.biz.alarm.application.dto;

import com.lge.winx.common.enums.MeasureLevelCode;
import lombok.Builder;
import lombok.Getter;

/**
 * 승인 반려 알림 전송 명령.
 */
@Getter
@Builder
public class ApprovalRejectedAlarmNotifyCommand {

    private final Long nodeBusinessId;
    private final Long nodeMeasureId;    // Measure PK (id)
    private final String measureTrackingId;     // Measure Tracking ID (예: M00001)
    private final String measureName;
    private final MeasureLevelCode measureLevelCode;
    private final String receiverMeasureOwnerId;  // 수신자 (Measure Owner) ID
    private final String comment;     // 반려 사유
}
