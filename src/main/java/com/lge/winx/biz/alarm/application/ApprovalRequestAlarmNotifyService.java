package com.lge.winx.biz.alarm.application;

import com.lge.winx.biz.alarm.application.dto.AlarmCreateCommand;
import com.lge.winx.biz.alarm.application.dto.ApprovalRequestAlarmNotifyCommand;
import com.lge.winx.biz.alarm.application.port.AlarmCreateUseCase;
import com.lge.winx.biz.alarm.application.port.ApprovalRequestAlarmNotifyUseCase;
import com.lge.winx.common.enums.ComAlarmActionCode;
import com.lge.winx.common.enums.MeasureLevelCode;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * IL 승인 요청 시 승인자에게 알림 전송 Service.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class ApprovalRequestAlarmNotifyService implements ApprovalRequestAlarmNotifyUseCase {

    private static final String STAGE_NAME_IL1 = "Identification";
    private static final String STAGE_NAME_IL2 = "Detailing";
    private static final String STAGE_NAME_IL3 = "Implementation";
    private static final String STAGE_NAME_IL4 = "Realization";

    private final AlarmCreateUseCase alarmCreateUseCase;

    @Override
    public void notify(ApprovalRequestAlarmNotifyCommand command) {
        String levelName = command.getMeasureLevelCode().getGateLevelName();
        String stageName = toStageName(command.getMeasureLevelCode());
        
        String title = String.format("%s %s %s", command.getMeasureTrackingId(), levelName, ComAlarmActionCode.APPROVAL_REQUEST.getName());
        String titleEn = String.format("%s %s %s", command.getMeasureTrackingId(), levelName, ComAlarmActionCode.APPROVAL_REQUEST.getNameEn());
        String message = String.format("%s %s %s 단계 승인 요청이 있습니다.",
                command.getMeasureName(), levelName, stageName);
        String messageEn = String.format("Approval request for %s %s %s stage.",
                command.getMeasureName(), levelName, stageName);

        createAlarm(command.getNodeBusinessId(), command.getNodeMeasureId(),
                ComAlarmActionCode.APPROVAL_REQUEST, title, message, titleEn, messageEn, command.getReceiverApproverId());
    }

    private String toStageName(MeasureLevelCode level) {
        return switch (level) {
            case IL1 -> STAGE_NAME_IL1;
            case IL2 -> STAGE_NAME_IL2;
            case IL3 -> STAGE_NAME_IL3;
            case IL4 -> STAGE_NAME_IL4;
            default -> "";
        };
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
