package com.lge.winx.biz.alarm.application.dto;

import lombok.Builder;
import lombok.Getter;

/**
 * 권한 이관 승인 완료 알림 전송 명령.
 */
@Getter
@Builder
public class PermissionTransferApprovalAlarmNotifyCommand {

    private final Long nodeBusinessId;
    private final Long nodeMeasureId;    // Measure PK (id)
    private final String measureTrackingId;     // Measure Tracking ID (예: M00001)
    private final String measureName;
    private final Long toOwnerId;                   // 변경 후 Owner ID
    private final String receiverFromOwnerId;      // 수신자 (기존 Owner) ID
}
