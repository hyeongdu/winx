package com.lge.winx.biz.alarm.application.dto;

import lombok.Builder;
import lombok.Getter;

/**
 * 권한 이관 요청 알림 전송 명령.
 */
@Getter
@Builder
public class AuthorityTransferRequestAlarmNotifyCommand {

    private final Long nodeBusinessId;
    private final Long nodeMeasureId;
    private final String measureTrackingId;
    private final String measureName;
    private final Long toOwnerId;
    private final String comment;
    private final String receiverPmoId;
}
