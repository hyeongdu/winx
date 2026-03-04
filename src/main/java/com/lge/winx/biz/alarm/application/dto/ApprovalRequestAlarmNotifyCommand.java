package com.lge.winx.biz.alarm.application.dto;

import com.lge.winx.common.enums.MeasureLevelCode;
import lombok.Builder;
import lombok.Getter;

/**
 * 승인 요청 알림 전송 명령.
 */
@Getter
@Builder
public class ApprovalRequestAlarmNotifyCommand {

    private final Long nodeBusinessId;
    private final Long nodeMeasureId;    // Measure PK (id)
    private final String measureTrackingId;     // Measure Tracking ID (예: M00001)
    private final String measureName;
    private final MeasureLevelCode measureLevelCode;
    private final String receiverApproverId;     // 수신자 (승인자) ID
}
