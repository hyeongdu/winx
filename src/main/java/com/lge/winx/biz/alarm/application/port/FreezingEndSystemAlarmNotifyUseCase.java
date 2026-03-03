package com.lge.winx.biz.alarm.application.port;

import com.lge.winx.biz.alarm.application.dto.FreezingEndSystemAlarmNotifyCommand;

/**
 * Freezing 종료 알림 전송 UseCase.
 */
public interface FreezingEndSystemAlarmNotifyUseCase {

    void notify(FreezingEndSystemAlarmNotifyCommand command);
}

