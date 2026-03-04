package com.lge.winx.biz.alarm.application;

import com.lge.winx.biz.alarm.application.dto.AlarmCreateCommand;
import com.lge.winx.biz.alarm.application.dto.ApprovalRejectedAlarmNotifyCommand;
import com.lge.winx.biz.alarm.application.port.AlarmCreateUseCase;
import com.lge.winx.biz.alarm.application.port.ApprovalRejectedAlarmNotifyUseCase;
import com.lge.winx.common.enums.ComAlarmActionCode;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * IL 승인 반려 시 Measure Owner에게 알림 전송 Service.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class ApprovalRejectedAlarmNotifyService implements ApprovalRejectedAlarmNotifyUseCase {

    private final AlarmCreateUseCase alarmCreateUseCase;

    @Override
    public void notify(ApprovalRejectedAlarmNotifyCommand command) {
        String levelName = command.getMeasureLevelCode().getGateLevelName();
        String comment = command.getComment() != null ? command.getComment() : "";
        
        String title = String.format("%s %s %s", command.getMeasureTrackingId(), levelName, ComAlarmActionCode.APPROVAL_REJECTED.getName());
        String titleEn = String.format("%s %s %s", command.getMeasureTrackingId(), levelName, ComAlarmActionCode.APPROVAL_REJECTED.getNameEn());
        String message = String.format("%s %s 단계 승인이 반려되었습니다. 사유: %s",
                command.getMeasureName(), levelName, comment);
        String messageEn = String.format("Approval for %s %s stage has been rejected. Reason: %s",
                command.getMeasureName(), levelName, comment);

        createAlarm(command.getNodeBusinessId(), command.getNodeMeasureId(),
                ComAlarmActionCode.APPROVAL_REJECTED, title, message, titleEn, messageEn, command.getReceiverMeasureOwnerId());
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
