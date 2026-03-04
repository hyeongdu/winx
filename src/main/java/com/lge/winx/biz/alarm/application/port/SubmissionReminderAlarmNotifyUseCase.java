package com.lge.winx.biz.alarm.application.port;

import com.lge.winx.biz.alarm.application.dto.SubmissionReminderAlarmNotifyCommand;

/**
 * 월간 제출 독촉 시 알림 전송 UseCase.
 */
public interface SubmissionReminderAlarmNotifyUseCase {

    void notify(SubmissionReminderAlarmNotifyCommand command);
}

