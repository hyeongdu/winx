package com.lge.winx.biz.alarm.application;

import com.lge.winx.biz.alarm.application.dto.AlarmCreateCommand;
import com.lge.winx.biz.alarm.application.dto.SubmissionReminderAlarmNotifyCommand;
import com.lge.winx.biz.alarm.application.port.AlarmCreateUseCase;
import com.lge.winx.biz.alarm.application.port.SubmissionReminderAlarmNotifyUseCase;
import com.lge.winx.common.enums.ComAlarmActionCode;
import java.time.format.DateTimeFormatter;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 월간 제출 마감 독촉 시 Measure Owner에게 알림 전송 Service.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class SubmissionReminderAlarmNotifyService implements SubmissionReminderAlarmNotifyUseCase {

    private final AlarmCreateUseCase alarmCreateUseCase;

    @Override
    public void notify(SubmissionReminderAlarmNotifyCommand command) {
        String title = "월간 제출 독촉";
        String titleEn = "Monthly submission reminder";

        String yearMonthText = String.format("%04d-%02d", command.getYear(), command.getMonth());
        String dueDateTimeText = command.getDueDateTime()
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));

        String message = String.format("%s 월간 제출 마감일(%s)이 임박했습니다. 미제출 Measure: %d건",
                yearMonthText, dueDateTimeText, command.getPendingMeasureCount());
        String messageEn = String.format("%s monthly submission deadline (%s) is approaching. Pending measures: %d",
                yearMonthText, dueDateTimeText, command.getPendingMeasureCount());

        createAlarm(command.getNodeBusinessId(), null,
                ComAlarmActionCode.SUBMISSION_REMINDER, title, message, titleEn, messageEn, command.getReceiverMeasureOwnerId());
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

