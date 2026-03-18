package com.lge.winx.biz.alarm.application;

import com.lge.winx.biz.alarm.application.dto.AlarmCreateCommand;
import com.lge.winx.biz.alarm.application.dto.TaskCompleteAlarmNotifyCommand;
import com.lge.winx.biz.alarm.application.port.AlarmCreateUseCase;
import com.lge.winx.biz.alarm.application.port.TaskCompleteAlarmNotifyUseCase;
import com.lge.winx.common.enums.ComAlarmActionCode;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Task 완료 시 Controller, Measure Owner에게 알림 전송 Service.
 */
@Service
@Slf4j
@RequiredArgsConstructor
@Transactional
public class TaskCompleteAlarmNotifyService implements TaskCompleteAlarmNotifyUseCase {

    private final AlarmCreateUseCase alarmCreateUseCase;

    @Override
    public void notify(TaskCompleteAlarmNotifyCommand command) {
        try {
            String title = String.format("%s %s", command.getMeasureTrackingId(), ComAlarmActionCode.TASK_COMPLETE.getName());
            String titleEn = String.format("%s %s", command.getMeasureTrackingId(), ComAlarmActionCode.TASK_COMPLETE.getNameEn());

            List<String> taskNames = command.getTaskNames();
            if (taskNames == null || taskNames.isEmpty()) {
                throw new IllegalArgumentException("taskNames is required and must not be empty");
            }
            String joinedTaskNames = String.join("\", \"", taskNames);

            String message = String.format("%s Task \"%s\"이(가) 완료되었습니다.",
                    command.getMeasureName(), joinedTaskNames);
            String messageEn = String.format("Task \"%s\" for %s has been completed.",
                    joinedTaskNames, command.getMeasureName());

            List<String> receiverIds = buildReceiverIds(command);

            createAlarm(command.getNodeBusinessId(), command.getNodeMeasureId(),
                    ComAlarmActionCode.TASK_COMPLETE, title, message, titleEn, messageEn, receiverIds);
        } catch (Exception e) {
            log.error("TaskComplete alarm validation/notify failed but suppressed. command={}", command, e);
            return;
        }
    }

    private List<String> buildReceiverIds(TaskCompleteAlarmNotifyCommand command) {
        List<String> receiverIds = new ArrayList<>(2);
        if (command.getControllerId() != null) {
            receiverIds.add(command.getControllerId());
        }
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
