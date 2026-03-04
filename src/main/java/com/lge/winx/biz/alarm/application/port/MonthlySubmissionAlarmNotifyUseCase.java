package com.lge.winx.biz.alarm.application.port;

import com.lge.winx.biz.alarm.application.dto.MonthlySubmissionAlarmNotifyCommand;

/**
 * 월간 제출 완료 시 알림 전송 UseCase.
 */
public interface MonthlySubmissionAlarmNotifyUseCase {

    void notify(MonthlySubmissionAlarmNotifyCommand command);
}

