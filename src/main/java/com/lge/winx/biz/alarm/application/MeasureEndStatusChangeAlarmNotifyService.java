package com.lge.winx.biz.alarm.application;

import com.lge.winx.biz.alarm.application.dto.AlarmCreateCommand;
import com.lge.winx.biz.alarm.application.dto.MeasureEndStatusChangeAlarmNotifyCommand;
import com.lge.winx.biz.alarm.application.port.AlarmCreateUseCase;
import com.lge.winx.biz.alarm.application.port.MeasureEndStatusChangeAlarmNotifyUseCase;
import com.lge.winx.common.enums.ComAlarmActionCode;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Measure 종료 시 Measure Owner 및 Controller에게 상태 변경 알림 전송 Service.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class MeasureEndStatusChangeAlarmNotifyService implements MeasureEndStatusChangeAlarmNotifyUseCase {

    private final AlarmCreateUseCase alarmCreateUseCase;

    @Override
    public void notify(MeasureEndStatusChangeAlarmNotifyCommand command) {
        String title = String.format("%s Measure 종료", command.getMeasureTrackingId());
        String titleEn = String.format("%s Measure Closed", command.getMeasureTrackingId());
        String message = String.format("%s Measure가 종료 처리되었습니다.", command.getMeasureName());
        String messageEn = String.format("Measure %s has been closed.", command.getMeasureName());

        List<String> receiverIds = buildReceiverIds(command);

        createAlarm(command.getNodeBusinessId(), command.getNodeMeasureId(),
                ComAlarmActionCode.STATUS_CHANGE, title, message, titleEn, messageEn, receiverIds);
    }

    private List<String> buildReceiverIds(MeasureEndStatusChangeAlarmNotifyCommand command) {
        List<String> receiverIds = new ArrayList<>(2);
        if (command.getMeasureOwnerId() != null) {
            receiverIds.add(command.getMeasureOwnerId());
        }
        if (command.getControllerId() != null) {
            receiverIds.add(command.getControllerId());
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

