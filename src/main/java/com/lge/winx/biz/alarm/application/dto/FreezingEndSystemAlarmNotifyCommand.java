package com.lge.winx.biz.alarm.application.dto;

import lombok.Builder;
import lombok.Getter;

/**
 * Freezing 종료 알림 전송 명령.
 * 특정 사업에 대해 종료 이벤트를 전달한다.
 */
@Getter
@Builder
public class FreezingEndSystemAlarmNotifyCommand {

    /** Freezing 대상 사업 ID */
    private final Long nodeBusinessId;
}

