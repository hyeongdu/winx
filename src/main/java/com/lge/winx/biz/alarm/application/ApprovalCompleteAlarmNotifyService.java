package com.lge.winx.biz.alarm.application;

import com.lge.winx.biz.alarm.application.dto.AlarmCreateCommand;
import com.lge.winx.biz.alarm.application.dto.ApprovalCompleteAlarmNotifyCommand;
import com.lge.winx.biz.alarm.application.port.AlarmCreateUseCase;
import com.lge.winx.biz.alarm.application.port.ApprovalCompleteAlarmNotifyUseCase;
import com.lge.winx.common.enums.ComAlarmActionCode;
import com.lge.winx.common.enums.MeasureLevelCode;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * IL 승인 완료 시 Measure Owner에게 알림 전송 Service.
 */
@Service
@Slf4j
@RequiredArgsConstructor
@Transactional
public class ApprovalCompleteAlarmNotifyService implements ApprovalCompleteAlarmNotifyUseCase {

    private static final String STAGE_NAME_IL1 = "Identification";
    private static final String STAGE_NAME_IL2 = "Detailing";
    private static final String STAGE_NAME_IL3 = "Implementation";
    private static final String STAGE_NAME_IL4 = "Realization";

    private final AlarmCreateUseCase alarmCreateUseCase;

    @Override
    public void notify(ApprovalCompleteAlarmNotifyCommand command) {
        try {
            MeasureLevelCode levelCode = command.getMeasureLevelCode();
            if (levelCode == null) {
                throw new IllegalArgumentException("measureLevelCode is required for approval complete alarm");
            }

            String levelName = levelCode.getGateLevelName();
            String title = String.format("%s %s %s", command.getMeasureTrackingId(), levelName, ComAlarmActionCode.APPROVAL_COMPLETE.getName());
            String titleEn = String.format("%s %s %s", command.getMeasureTrackingId(), levelName, ComAlarmActionCode.APPROVAL_COMPLETE.getNameEn());
            String message = buildApprovalCompleteMessage(command);
            String messageEn = buildApprovalCompleteMessageEn(command);

            createAlarm(command.getNodeBusinessId(), command.getNodeMeasureId(),
                    ComAlarmActionCode.APPROVAL_COMPLETE, title, message, titleEn, messageEn, command.getReceiverMeasureOwnerId());
        } catch (Exception e) {
            log.error("ApprovalComplete alarm validation/notify failed but suppressed. command={}", command, e);
            return;
        }
    }

    private String buildApprovalCompleteMessage(ApprovalCompleteAlarmNotifyCommand command) {
        MeasureLevelCode levelCode = command.getMeasureLevelCode();
        String levelName = levelCode.getGateLevelName();
        String stageName = toStageName(levelCode);

        if (levelCode == MeasureLevelCode.IL4) {
            return String.format("%s %s %s 단계가 승인되었습니다.", command.getMeasureName(), levelName, stageName);
        }

        String suffix = buildNextStageActivatedSuffixKo(levelCode);
        return String.format("%s %s %s 단계가 승인되었습니다. %s", command.getMeasureName(), levelName, stageName, suffix);
    }

    private String buildApprovalCompleteMessageEn(ApprovalCompleteAlarmNotifyCommand command) {
        MeasureLevelCode levelCode = command.getMeasureLevelCode();
        String levelName = levelCode.getGateLevelName();
        String stageName = toStageName(levelCode);

        if (levelCode == MeasureLevelCode.IL4) {
            return String.format("%s %s %s stage has been approved.", command.getMeasureName(), levelName, stageName);
        }

        String suffix = buildNextStageActivatedSuffixEn(levelCode);
        return String.format("%s %s %s stage has been approved. %s", command.getMeasureName(), levelName, stageName, suffix);
    }

    private String buildNextStageActivatedSuffixKo(MeasureLevelCode levelCode) {
        MeasureLevelCode nextLevel = switch (levelCode) {
            case IL1 -> MeasureLevelCode.IL2;
            case IL2 -> MeasureLevelCode.IL3;
            case IL3 -> MeasureLevelCode.IL4;
            default -> throw new IllegalArgumentException("Unsupported measureLevelCode for approval complete (ko): " + levelCode);
        };
        return String.format("%s 단계가 활성화되었습니다.", nextLevel.getGateLevelName());
    }

    private String buildNextStageActivatedSuffixEn(MeasureLevelCode levelCode) {
        MeasureLevelCode nextLevel = switch (levelCode) {
            case IL1 -> MeasureLevelCode.IL2;
            case IL2 -> MeasureLevelCode.IL3;
            case IL3 -> MeasureLevelCode.IL4;
            default -> throw new IllegalArgumentException("Unsupported measureLevelCode for approval complete (en): " + levelCode);
        };
        return String.format("%s stage has been activated.", nextLevel.getGateLevelName());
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
