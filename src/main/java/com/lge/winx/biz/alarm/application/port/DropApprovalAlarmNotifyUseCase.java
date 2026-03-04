package com.lge.winx.biz.alarm.application.port;

import com.lge.winx.biz.alarm.application.dto.DropApprovalAlarmNotifyCommand;

/**
 * Drop 승인 완료 시 Measure Owner에게 알림 전송 UseCase.
 */
public interface DropApprovalAlarmNotifyUseCase {

    void notify(DropApprovalAlarmNotifyCommand command);
}
