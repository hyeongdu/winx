package com.lge.winx.biz.alarm.application.dto;

import java.time.LocalDateTime;
import lombok.Builder;
import lombok.Getter;

/**
 * 월간 제출 독촉 알림 전송 명령.
 */
@Getter
@Builder
public class SubmissionReminderAlarmNotifyCommand {

    private final Long nodeBusinessId;
    private final Integer year;              // 예: 2026
    private final Integer month;             // 예: 1~12
    private final LocalDateTime dueDateTime; // 마감일시 (날짜+시간)
    private final int pendingMeasureCount;   // 미제출 Measure 개수
    private final String receiverMeasureOwnerId;   // 수신자 (Measure Owner) ID
}

