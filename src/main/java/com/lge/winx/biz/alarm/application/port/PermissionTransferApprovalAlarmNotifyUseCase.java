package com.lge.winx.biz.alarm.application.port;

import com.lge.winx.biz.alarm.application.dto.PermissionTransferApprovalAlarmNotifyCommand;

/**
 * 권한 이관 승인 완료 시 기존 Owner에게 알림 전송 UseCase.
 */
public interface PermissionTransferApprovalAlarmNotifyUseCase {

    void notify(PermissionTransferApprovalAlarmNotifyCommand command);
}
