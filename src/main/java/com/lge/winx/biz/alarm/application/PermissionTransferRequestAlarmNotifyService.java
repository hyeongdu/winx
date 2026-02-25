package com.lge.winx.biz.alarm.application;

import com.lge.winx.account.user.application.port.UserExistenceUseCase;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.biz.alarm.application.dto.AlarmCreateCommand;
import com.lge.winx.biz.alarm.application.dto.PermissionTransferRequestAlarmNotifyCommand;
import com.lge.winx.biz.alarm.application.port.AlarmCreateUseCase;
import com.lge.winx.biz.alarm.application.port.PermissionTransferRequestAlarmNotifyUseCase;
import com.lge.winx.common.enums.ComAlarmActionCode;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 권한 이관 요청 시 PMO에게 알림 전송 Service.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class PermissionTransferRequestAlarmNotifyService implements PermissionTransferRequestAlarmNotifyUseCase {

    private final AlarmCreateUseCase alarmCreateUseCase;
    private final UserExistenceUseCase userExistenceUseCase;

    @Override
    public void notify(PermissionTransferRequestAlarmNotifyCommand command) {
        String comment = command.getComment() != null ? command.getComment() : "";
        String toOwnerName = command.getToOwnerId() != null
                ? userExistenceUseCase.findById(command.getToOwnerId())
                        .map(User::getName)
                        .orElse("")
                : "";
        
        String title = String.format("%s %s", command.getMeasureTrackingId(), ComAlarmActionCode.PERMISSION_TRANSFER_REQUEST.getName());
        String titleEn = String.format("%s %s", command.getMeasureTrackingId(), ComAlarmActionCode.PERMISSION_TRANSFER_REQUEST.getNameEn());
        String message = String.format("%s 권한 이관 요청이 있습니다. 이관 대상: %s, 사유: %s",
                command.getMeasureName(), toOwnerName, comment);
        String messageEn = String.format("Permission transfer request for %s. Transfer to: %s, Reason: %s",
                command.getMeasureName(), toOwnerName, comment);

        createAlarm(command.getNodeBusinessId(), command.getNodeMeasureId(),
                ComAlarmActionCode.PERMISSION_TRANSFER_REQUEST, title, message, titleEn, messageEn, command.getReceiverPmoId());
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
