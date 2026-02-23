package com.lge.winx.biz.alarm.application.port;

import com.lge.winx.biz.alarm.application.dto.ApprovalRequestAlarmNotifyCommand;

/**
 * IL 승인 요청 시 승인자에게 알림 전송 UseCase.
 */
public interface ApprovalRequestAlarmNotifyUseCase {

    void notify(ApprovalRequestAlarmNotifyCommand command);
}
