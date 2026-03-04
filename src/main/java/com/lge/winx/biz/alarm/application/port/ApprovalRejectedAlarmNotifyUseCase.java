package com.lge.winx.biz.alarm.application.port;

import com.lge.winx.biz.alarm.application.dto.ApprovalRejectedAlarmNotifyCommand;

/**
 * IL 승인 반려 시 Measure Owner에게 알림 전송 UseCase.
 */
public interface ApprovalRejectedAlarmNotifyUseCase {

    void notify(ApprovalRejectedAlarmNotifyCommand command);
}
