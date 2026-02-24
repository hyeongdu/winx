package com.lge.winx.biz.alarm.application.port;

import com.lge.winx.biz.alarm.application.dto.PermissionTransferRequestAlarmNotifyCommand;

/**
 * 권한 이관 요청 시 PMO에게 알림 전송 UseCase.
 */
public interface PermissionTransferRequestAlarmNotifyUseCase {

    void notify(PermissionTransferRequestAlarmNotifyCommand command);
}
