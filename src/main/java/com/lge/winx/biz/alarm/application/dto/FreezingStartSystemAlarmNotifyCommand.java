package com.lge.winx.biz.alarm.application.dto;

import java.time.LocalDateTime;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

/**
 * Freezing 시작 알림 전송 명령.
 * 특정 사업에 대해 시작/종료 일시만 전달한다.
 */
@Getter
@Builder
public class FreezingStartSystemAlarmNotifyCommand {

    /** Freezing 대상 사업 ID */
    private final Long nodeBusinessId;
    /** Freezing 시작 일시 */
    private final LocalDateTime startDateTime;

    /** Freezing 종료 일시 */
    private final LocalDateTime endDateTime;
}

