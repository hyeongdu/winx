package com.lge.winx.biz.alarm.application;

import com.lge.winx.biz.alarm.application.dto.AlarmCreateCommand;
import com.lge.winx.biz.alarm.application.dto.FreezingEndSystemAlarmNotifyCommand;
import com.lge.winx.biz.alarm.application.port.AlarmCreateUseCase;
import com.lge.winx.biz.alarm.application.port.FreezingEndSystemAlarmNotifyUseCase;
import com.lge.winx.account.access.application.port.UserBusinessQueryUseCase;
import com.lge.winx.common.enums.ComAlarmActionCode;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Freezing 종료 알림 전송 Service.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class FreezingEndSystemAlarmNotifyService implements FreezingEndSystemAlarmNotifyUseCase {

    private final AlarmCreateUseCase alarmCreateUseCase;
    private final UserBusinessQueryUseCase userBusinessQueryUseCase;

    @Override
    public void notify(FreezingEndSystemAlarmNotifyCommand command) {
        if (command.getNodeBusinessId() == null) {
            return;
        }
        Long nodeBusinessId = command.getNodeBusinessId();

        String title = "전 시스템 Freezing 종료";
        String titleEn = "System-wide Freezing ended";
        String message = "Freezing이 해제되었습니다. 편집 및 승인이 가능합니다.";
        String messageEn = "Freezing has been lifted. Editing and approval are now available.";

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

