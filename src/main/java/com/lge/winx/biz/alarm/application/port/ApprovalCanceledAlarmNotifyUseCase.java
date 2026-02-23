package com.lge.winx.biz.alarm.application.port;

import com.lge.winx.biz.alarm.application.dto.ApprovalCanceledAlarmNotifyCommand;

/**
 * IL 승인 취소 시 Measure Owner에게 알림 전송 UseCase.
 */
public interface ApprovalCanceledAlarmNotifyUseCase {

    void notify(ApprovalCanceledAlarmNotifyCommand command);
}
