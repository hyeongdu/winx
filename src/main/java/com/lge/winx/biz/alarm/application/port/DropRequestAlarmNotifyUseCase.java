package com.lge.winx.biz.alarm.application.port;

import com.lge.winx.biz.alarm.application.dto.DropRequestAlarmNotifyCommand;

/**
 * Drop 요청 시 PMO에게 알림 전송 UseCase.
 */
public interface DropRequestAlarmNotifyUseCase {

    void notify(DropRequestAlarmNotifyCommand command);
}
