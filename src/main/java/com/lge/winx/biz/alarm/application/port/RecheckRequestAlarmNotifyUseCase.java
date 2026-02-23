package com.lge.winx.biz.alarm.application.port;

import com.lge.winx.biz.alarm.application.dto.RecheckRequestAlarmNotifyCommand;

/**
 * IL 재검토 요청 시 Measure Owner에게 알림 전송 UseCase.
 */
public interface RecheckRequestAlarmNotifyUseCase {

    void notify(RecheckRequestAlarmNotifyCommand command);
}
