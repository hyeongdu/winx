package com.lge.winx.biz.alarm.application;

import com.lge.winx.biz.alarm.application.dto.AlarmCreateCommand;
import com.lge.winx.biz.alarm.application.dto.DropApprovalAlarmNotifyCommand;
import com.lge.winx.biz.alarm.application.port.AlarmCreateUseCase;
import com.lge.winx.biz.alarm.application.port.DropApprovalAlarmNotifyUseCase;
import com.lge.winx.common.enums.ComAlarmActionCode;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Drop 승인 완료 시 Measure Owner에게 알림 전송 Service.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class DropApprovalAlarmNotifyService implements DropApprovalAlarmNotifyUseCase {

    private final AlarmCreateUseCase alarmCreateUseCase;

    @Override
    public void notify(DropApprovalAlarmNotifyCommand command) {
        String title = String.format("%s %s", command.getMeasureTrackingId(), ComAlarmActionCode.DROP_APPROVAL.getName());
        String titleEn = String.format("%s %s", command.getMeasureTrackingId(), ComAlarmActionCode.DROP_APPROVAL.getNameEn());
        String message = String.format("%s Drop 요청이 승인되었습니다. Measure가 Drop 상태로 변경되었습니다.",
                command.getMeasureName());
        String messageEn = String.format("Drop request for %s has been approved. Measure status has been changed to DROP.",
                command.getMeasureName());

        createAlarm(command.getNodeBusinessId(), command.getNodeMeasureId(),
                ComAlarmActionCode.DROP_APPROVAL, title, message, titleEn, messageEn, command.getReceiverMeasureOwnerId());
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
