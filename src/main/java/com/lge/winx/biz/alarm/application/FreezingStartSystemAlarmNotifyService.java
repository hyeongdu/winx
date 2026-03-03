package com.lge.winx.biz.alarm.application;

import com.lge.winx.biz.alarm.application.dto.AlarmCreateCommand;
import com.lge.winx.biz.alarm.application.dto.FreezingStartSystemAlarmNotifyCommand;
import com.lge.winx.biz.alarm.application.port.AlarmCreateUseCase;
import com.lge.winx.biz.alarm.application.port.FreezingStartSystemAlarmNotifyUseCase;
import com.lge.winx.account.access.application.port.UserBusinessQueryUseCase;
import com.lge.winx.common.enums.ComAlarmActionCode;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Freezing 시작 알림 전송 Service.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class FreezingStartSystemAlarmNotifyService implements FreezingStartSystemAlarmNotifyUseCase {

    private static final DateTimeFormatter DATE_TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final AlarmCreateUseCase alarmCreateUseCase;
    private final UserBusinessQueryUseCase userBusinessQueryUseCase;

    @Override
    public void notify(FreezingStartSystemAlarmNotifyCommand command) {
        if (command.getNodeBusinessId() == null) {
            return;
        }
        Long nodeBusinessId = command.getNodeBusinessId();

        String title = "전 시스템 Freezing 시작";
        String titleEn = "System-wide Freezing started";
        String startText = command.getStartDateTime() != null
                ? command.getStartDateTime().format(DATE_TIME_FORMAT)
                : "";
        String endText = command.getEndDateTime() != null
                ? command.getEndDateTime().format(DATE_TIME_FORMAT)
                : "";
        String message = String.format("%s~%s 동안 편집 및 승인이 차단됩니다.", startText, endText);
        String messageEn = String.format(
                "Editing and approval are blocked from %s to %s.", startText, endText);

        // 단일 사업에 속한 전체 활성 사용자 ID 조회
        List<Long> userIds = userBusinessQueryUseCase
                .findActiveUserIdsByBusinessIdWithAssignedRole(nodeBusinessId);
        List<String> receiverIds = userIds.stream()
                .filter(Objects::nonNull)
                .map(String::valueOf)
                .distinct()
                .toList();
        if (receiverIds.isEmpty()) {
            return;
        }

        alarmCreateUseCase.createAlarms(AlarmCreateCommand.builder()
                .nodeBusinessId(nodeBusinessId)
                .nodeMeasureId(null)
                .alarmActionCode(ComAlarmActionCode.SYSTEM)
                .title(title)
                .titleEn(titleEn)
                .message(message)
                .messageEn(messageEn)
                .receiverIds(receiverIds)
                .build());
    }
}

