package com.lge.winx.biz.alarm.application.port;

import com.lge.winx.biz.alarm.application.dto.MeasureCreatedStatusChangeAlarmNotifyCommand;

/**
 * Measure 생성(IL0 승인) 상태 변경 시 알림 전송 UseCase.
 */
public interface MeasureCreatedStatusChangeAlarmNotifyUseCase {

    void notify(MeasureCreatedStatusChangeAlarmNotifyCommand command);
}

