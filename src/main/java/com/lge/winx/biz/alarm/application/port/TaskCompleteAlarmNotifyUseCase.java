package com.lge.winx.biz.alarm.application.port;

import com.lge.winx.biz.alarm.application.dto.TaskCompleteAlarmNotifyCommand;

/**
 * Task 완료 시 알림 전송 UseCase.
 */
public interface TaskCompleteAlarmNotifyUseCase {

    void notify(TaskCompleteAlarmNotifyCommand command);
}

