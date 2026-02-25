package com.lge.winx.biz.alarm.application;

import com.lge.winx.account.user.application.port.UserExistenceUseCase;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.biz.alarm.application.dto.AlarmCreateCommand;
import com.lge.winx.biz.alarm.application.dto.PermissionTransferApprovalAlarmNotifyCommand;
import com.lge.winx.biz.alarm.application.port.AlarmCreateUseCase;
import com.lge.winx.biz.alarm.application.port.PermissionTransferApprovalAlarmNotifyUseCase;
import com.lge.winx.common.enums.ComAlarmActionCode;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 권한 이관 승인 완료 시 기존 Owner에게 알림 전송 Service.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class PermissionTransferApprovalAlarmNotifyService implements PermissionTransferApprovalAlarmNotifyUseCase {

    private final AlarmCreateUseCase alarmCreateUseCase;
    private final UserExistenceUseCase userExistenceUseCase;

    @Override
    public void notify(PermissionTransferApprovalAlarmNotifyCommand command) {
        String toOwnerName = command.getToOwnerId() != null
                ? userExistenceUseCase.findById(command.getToOwnerId())
                        .map(User::getName)
                        .orElse("")
                : "";
        
        String title = String.format("%s %s", command.getMeasureTrackingId(), ComAlarmActionCode.PERMISSION_TRANSFER_APPROVAL.getName());
        String titleEn = String.format("%s %s", command.getMeasureTrackingId(), ComAlarmActionCode.PERMISSION_TRANSFER_APPROVAL.getNameEn());
        String message = String.format("%s 권한 이관이 승인되었습니다. Owner: %s",
                command.getMeasureName(), toOwnerName);
        String messageEn = String.format("Permission transfer for %s has been approved. Owner: %s",
                command.getMeasureName(), toOwnerName);

        createAlarm(command.getNodeBusinessId(), command.getNodeMeasureId(),
                ComAlarmActionCode.PERMISSION_TRANSFER_APPROVAL, title, message, titleEn, messageEn, command.getReceiverFromOwnerId());
    }

    private void createAlarm(Long nodeBusinessId, Long nodeMeasureId, ComAlarmActionCode actionCode,
                             String title, String message, String titleEn, String messageEn, String receiverId) {
        alarmCreateUseCase.createAlarms(AlarmCreateCommand.builder()
                .nodeBusinessId(nodeBusinessId)
                .nodeMeasureId(nodeMeasureId)
                .alarmActionCode(actionCode)
                .title(title)
                .titleEn(titleEn)
                .message(message)
                .messageEn(messageEn)
                .receiverIds(List.of(receiverId))
                .build());
    }
}
