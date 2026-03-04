package com.lge.winx.biz.alarm.application.port;

import com.lge.winx.biz.alarm.application.dto.FreezingStartSystemAlarmNotifyCommand;

/**
 * Freezing 시작 알림 전송 UseCase.
 */
public interface FreezingStartSystemAlarmNotifyUseCase {

    void notify(FreezingStartSystemAlarmNotifyCommand command);
}

