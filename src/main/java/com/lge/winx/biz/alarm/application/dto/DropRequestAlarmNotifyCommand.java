package com.lge.winx.biz.alarm.application.dto;

import lombok.Builder;
import lombok.Getter;

/**
 * Drop 요청 알림 전송 명령.
 */
@Getter
@Builder
public class DropRequestAlarmNotifyCommand {

    private final Long nodeBusinessId;
    private final Long nodeMeasureId;    // Measure PK (id)
    private final String measureTrackingId;     // Measure Tracking ID (예: M00001)
    private final String measureName;
    private final String comment;        // Drop 사유
    private final String receiverPmoId;          // 수신자 (PMO) ID
}
