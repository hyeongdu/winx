package com.lge.winx.biz.alarm.application;

import com.lge.winx.biz.alarm.application.dto.AlarmCreateCommand;
import com.lge.winx.biz.alarm.application.dto.MeasureCreatedStatusChangeAlarmNotifyCommand;
import com.lge.winx.biz.alarm.application.port.AlarmCreateUseCase;
import com.lge.winx.biz.alarm.application.port.MeasureCreatedStatusChangeAlarmNotifyUseCase;
import com.lge.winx.biz.biznodes.application.dto.NodePathContextDto;
import com.lge.winx.common.enums.ComAlarmActionCode;
import java.util.ArrayList;
import java.util.List;
import java.util.StringJoiner;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Measure 생성(IL0 승인) 시 Measure Owner에게 상태 변경 알림 전송 Service.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class MeasureCreatedStatusChangeAlarmNotifyService implements MeasureCreatedStatusChangeAlarmNotifyUseCase {

    private final AlarmCreateUseCase alarmCreateUseCase;

    @Override
    public void notify(MeasureCreatedStatusChangeAlarmNotifyCommand command) {
        String title = String.format("%s Measure 생성 완료", command.getMeasureTrackingId());
        String titleEn = String.format("%s Measure Created", command.getMeasureTrackingId());

        String modulePath = buildModulePath(command.getNodePathContext());

        String message;
        String messageEn;
        if (modulePath != null && !modulePath.isBlank()) {
            message = String.format("%s Measure가 성공적으로 생성되었습니다. Module: %s",
                    command.getMeasureName(), modulePath);
            messageEn = String.format("Measure %s has been successfully created. Module: %s",
                    command.getMeasureName(), modulePath);
        } else {
            message = String.format("%s Measure가 성공적으로 생성되었습니다.",
                    command.getMeasureName());
            messageEn = String.format("Measure %s has been successfully created.",
                    command.getMeasureName());
        }

        List<String> receiverIds = buildReceiverIds(command);

        createAlarm(command.getNodeBusinessId(), command.getNodeMeasureId(),
                ComAlarmActionCode.STATUS_CHANGE, title, message, titleEn, messageEn, receiverIds);
    }

    private String buildModulePath(NodePathContextDto ctx) {
        if (ctx == null) {
            return null;
        }
        StringJoiner joiner = new StringJoiner(" > ");
        if (ctx.getModuleName() != null && !ctx.getModuleName().isBlank()) {
            joiner.add(ctx.getModuleName());
        }
        if (ctx.getWorkstreamName() != null && !ctx.getWorkstreamName().isBlank()) {
            joiner.add(ctx.getWorkstreamName());
        }
        if (ctx.getProjectName() != null && !ctx.getProjectName().isBlank()) {
            joiner.add(ctx.getProjectName());
        }
        if (ctx.getInitiativeName() != null && !ctx.getInitiativeName().isBlank()) {
            joiner.add(ctx.getInitiativeName());
        }
        return joiner.toString();
    }

    private List<String> buildReceiverIds(MeasureCreatedStatusChangeAlarmNotifyCommand command) {
        List<String> receiverIds = new ArrayList<>(1);
        if (command.getMeasureOwnerId() != null) {
            receiverIds.add(command.getMeasureOwnerId());
        }
        return receiverIds;
    }

    private void createAlarm(Long nodeBusinessId, Long nodeMeasureId, ComAlarmActionCode actionCode,
                             String title, String message, String titleEn, String messageEn, List<String> receiverIds) {
        alarmCreateUseCase.createAlarms(AlarmCreateCommand.builder()
                .nodeBusinessId(nodeBusinessId)
                .nodeMeasureId(nodeMeasureId)
                .alarmActionCode(actionCode)
                .title(title)
                .titleEn(titleEn)
                .message(message)
                .messageEn(messageEn)
                .receiverIds(receiverIds)
                .build());
    }
}

