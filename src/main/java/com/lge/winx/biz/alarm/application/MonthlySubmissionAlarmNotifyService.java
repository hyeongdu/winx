package com.lge.winx.biz.alarm.application;

import com.lge.winx.biz.alarm.application.dto.AlarmCreateCommand;
import com.lge.winx.biz.alarm.application.dto.MonthlySubmissionAlarmNotifyCommand;
import com.lge.winx.biz.alarm.application.port.AlarmCreateUseCase;
import com.lge.winx.biz.alarm.application.port.MonthlySubmissionAlarmNotifyUseCase;
import com.lge.winx.common.enums.ComAlarmActionCode;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 월간 제출 완료 시 PMO에게 알림 전송 Service.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class MonthlySubmissionAlarmNotifyService implements MonthlySubmissionAlarmNotifyUseCase {

    private final AlarmCreateUseCase alarmCreateUseCase;

    @Override
    public void notify(MonthlySubmissionAlarmNotifyCommand command) {
        String title = String.format("%s 월간 제출 완료", command.getMeasureTrackingId());
        String titleEn = String.format("%s Monthly submission completed", command.getMeasureTrackingId());

        String yearMonthText = String.format("%04d-%02d", command.getYear(), command.getMonth());

        String message = String.format("%s %s 월간 제출이 완료되었습니다.",
                command.getMeasureName(), yearMonthText);
        String messageEn = String.format("%s monthly submission for %s has been completed.",
                yearMonthText, command.getMeasureName());

        createAlarm(command.getNodeBusinessId(), command.getNodeMeasureId(),
                ComAlarmActionCode.MONTHLY_SUBMISSION, title, message, titleEn, messageEn, command.getReceiverPmoId());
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

