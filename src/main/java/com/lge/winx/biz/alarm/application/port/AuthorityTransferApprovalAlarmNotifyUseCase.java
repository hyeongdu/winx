package com.lge.winx.biz.alarm.application.port;

import com.lge.winx.biz.alarm.application.dto.AuthorityTransferApprovalAlarmNotifyCommand;

/**
 * 권한 이관 승인 완료 시 기존 Owner에게 알림 전송 UseCase.
 */
public interface AuthorityTransferApprovalAlarmNotifyUseCase {

    void notify(AuthorityTransferApprovalAlarmNotifyCommand command);
}

