package com.lge.winx.biz.alarm.application;

import com.lge.winx.biz.alarm.application.dto.AlarmCreateCommand;
import com.lge.winx.biz.alarm.application.dto.ApprovalReminderAlarmNotifyCommand;
import com.lge.winx.biz.alarm.application.port.AlarmCreateUseCase;
import com.lge.winx.biz.alarm.application.port.ApprovalReminderAlarmNotifyUseCase;
import com.lge.winx.common.enums.ComAlarmActionCode;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 승인 독촉 시 해당 건의 승인자(Controller/Module Leader/PMO 중 1명)에게 알림 전송 Service.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class ApprovalReminderAlarmNotifyService implements ApprovalReminderAlarmNotifyUseCase {

    private final AlarmCreateUseCase alarmCreateUseCase;

    @Override
    public void notify(ApprovalReminderAlarmNotifyCommand command) {
        if (command.getReceiverId() == null || command.getReceiverId().isBlank()) {
            return;
        }
        String title = "승인 독촉";
        String titleEn = "Approval reminder";

        String measureIdListText = command.getMeasureTrackingIds() == null || command.getMeasureTrackingIds().isEmpty()
                ? ""
                : command.getMeasureTrackingIds().stream().collect(Collectors.joining(", "));
        String message = String.format("미처리 승인 요청이 있습니다. Measure: %s", measureIdListText);
        String messageEn = String.format("You have pending approval request(s). Measure: %s", measureIdListText);

        alarmCreateUseCase.createAlarms(AlarmCreateCommand.builder()
                .nodeBusinessId(command.getNodeBusinessId())
                .nodeMeasureId(null)
                .alarmActionCode(ComAlarmActionCode.APPROVAL_REMINDER)
                .title(title)
                .titleEn(titleEn)
                .message(message)
                .messageEn(messageEn)
                .receiverIds(List.of(command.getReceiverId()))
                .regId(command.getRegId())
                .build());
    }
}
