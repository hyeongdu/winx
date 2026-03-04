package com.lge.winx.biz.alarm.application.port;

import com.lge.winx.biz.alarm.application.dto.ApprovalReminderAlarmNotifyCommand;

/**
 * 승인 독촉 시 알림 전송 UseCase.
 */
public interface ApprovalReminderAlarmNotifyUseCase {

    void notify(ApprovalReminderAlarmNotifyCommand command);
}
