package com.lge.winx.biz.alarm.application.dto;

import lombok.Builder;
import lombok.Getter;

/**
 * 권한 이관 요청 알림 전송 명령.
 */
@Getter
@Builder
public class PermissionTransferRequestAlarmNotifyCommand {

    private final Long nodeBusinessId;
    private final Long nodeMeasureId;    // Measure PK (id)
    private final String measureTrackingId;     // Measure Tracking ID (예: M00001)
    private final String measureName;
    private final Long toOwnerId;         // 이관 대상자 ID
    private final String comment;         // 이관 사유
    private final String receiverPmoId;   // 수신자 (PMO) ID
}
