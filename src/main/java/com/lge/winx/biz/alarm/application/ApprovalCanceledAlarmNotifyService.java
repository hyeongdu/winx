package com.lge.winx.biz.alarm.application;

import com.lge.winx.biz.alarm.application.dto.AlarmCreateCommand;
import com.lge.winx.biz.alarm.application.dto.ApprovalCanceledAlarmNotifyCommand;
import com.lge.winx.biz.alarm.application.port.AlarmCreateUseCase;
import com.lge.winx.biz.alarm.application.port.ApprovalCanceledAlarmNotifyUseCase;
import com.lge.winx.common.enums.ComAlarmActionCode;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * IL 승인 취소 시 Measure Owner에게 알림 전송 Service.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class ApprovalCanceledAlarmNotifyService implements ApprovalCanceledAlarmNotifyUseCase {

    private final AlarmCreateUseCase alarmCreateUseCase;

    @Override
    public void notify(ApprovalCanceledAlarmNotifyCommand command) {
        String levelName = command.getMeasureLevelCode().getGateLevelName();
        
        String title = String.format("%s %s %s", command.getMeasureTrackingId(), levelName, ComAlarmActionCode.APPROVAL_CANCELED.getName());
        String titleEn = String.format("%s %s %s", command.getMeasureTrackingId(), levelName, ComAlarmActionCode.APPROVAL_CANCELED.getNameEn());
        String message = String.format("%s %s 단계 승인이 취소되었습니다. 다시 승인 요청이 가능합니다.",
                command.getMeasureName(), levelName);
        String messageEn = String.format("Approval for %s %s stage has been canceled. You can request approval again.",
                command.getMeasureName(), levelName);

        createAlarm(command.getNodeBusinessId(), command.getNodeMeasureId(),
                ComAlarmActionCode.APPROVAL_CANCELED, title, message, titleEn, messageEn, command.getReceiverMeasureOwnerId());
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
