package com.lge.winx.biz.alarm.application;

import com.lge.winx.biz.alarm.application.dto.AlarmCreateCommand;
import com.lge.winx.biz.alarm.application.dto.DropRequestAlarmNotifyCommand;
import com.lge.winx.biz.alarm.application.port.AlarmCreateUseCase;
import com.lge.winx.biz.alarm.application.port.DropRequestAlarmNotifyUseCase;
import com.lge.winx.common.enums.ComAlarmActionCode;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Drop 요청 시 PMO에게 알림 전송 Service.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class DropRequestAlarmNotifyService implements DropRequestAlarmNotifyUseCase {

    private final AlarmCreateUseCase alarmCreateUseCase;

    @Override
    public void notify(DropRequestAlarmNotifyCommand command) {
        String title = String.format("%s %s", command.getMeasureTrackingId(), ComAlarmActionCode.DROP_REQUEST.getName());
        String titleEn = String.format("%s %s", command.getMeasureTrackingId(), ComAlarmActionCode.DROP_REQUEST.getNameEn());
        String comment = command.getComment() != null ? command.getComment().trim() : "";

        String message;
        String messageEn;
        if (comment != null && !comment.isBlank()) {
            message = String.format("%s Drop(취소) 요청이 있습니다. 사유: %s",
                    command.getMeasureName(), comment);
            messageEn = String.format("Drop request for %s. Reason: %s",
                    command.getMeasureName(), comment);
        } else {
            message = String.format("%s Drop(취소) 요청이 있습니다.",
                    command.getMeasureName());
            messageEn = String.format("Drop request for %s.",
                    command.getMeasureName());
        }

        createAlarm(command.getNodeBusinessId(), command.getNodeMeasureId(),
                ComAlarmActionCode.DROP_REQUEST, title, message, titleEn, messageEn, command.getReceiverPmoId());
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
