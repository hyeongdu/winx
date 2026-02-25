package com.lge.winx.biz.alarm.application.port;

import com.lge.winx.biz.alarm.application.dto.MeasureEndStatusChangeAlarmNotifyCommand;

/**
 * Measure 종료 상태 변경 시 알림 전송 UseCase.
 */
public interface MeasureEndStatusChangeAlarmNotifyUseCase {

    void notify(MeasureEndStatusChangeAlarmNotifyCommand command);
}

