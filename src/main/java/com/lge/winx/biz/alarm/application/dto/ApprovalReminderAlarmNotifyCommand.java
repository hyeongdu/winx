package com.lge.winx.biz.alarm.application.dto;

import java.util.List;
import lombok.Builder;
import lombok.Getter;

/**
 * 승인 독촉 알림 전송 명령.
 * 미처리 승인 요청이 있는 해당 건의 승인자(Controller / Module Leader / PMO 중 1명)에게 알림 전송.
 */
@Getter
@Builder
public class ApprovalReminderAlarmNotifyCommand {

    private final Long nodeBusinessId;
    /** 미처리 승인 요청 Measure ID 목록 (예: M00001, M00002) */
    private final List<String> measureTrackingIds;
    /** 수신자 ID (해당 미처리 승인 건의 승인자 1명) */
    private final String receiverId;
    /** 알림 등록자 ID (스케줄러 호출 시 "SYSTEM" 등) */
    private final String regId;
}
