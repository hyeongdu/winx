package com.lge.winx.biz.alarm.application;

import com.lge.winx.biz.alarm.application.dto.AlarmCreateCommand;
import com.lge.winx.biz.alarm.application.dto.NoticeAlarmNotifyCommand;
import com.lge.winx.biz.alarm.application.port.AlarmCreateUseCase;
import com.lge.winx.biz.alarm.application.port.NoticeAlarmNotifyUseCase;
import com.lge.winx.account.access.application.port.UserBusinessQueryUseCase;
import com.lge.winx.common.enums.ComAlarmActionCode;
import com.lge.winx.account.user.enums.Role;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 새 공지사항 등록 시 대상 사업·공지대상(역할) 기준으로 수신자 조회 후 알림 전송 Service.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class NoticeAlarmNotifyService implements NoticeAlarmNotifyUseCase {

    private static final DateTimeFormatter WRITTEN_AT_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final AlarmCreateUseCase alarmCreateUseCase;
    private final UserBusinessQueryUseCase userBusinessQueryUseCase;

    @Override
    public void notify(NoticeAlarmNotifyCommand command) {
        if (command.getNodeBusinessId() == null
                || command.getRecipientRoleCodes() == null || command.getRecipientRoleCodes().isEmpty()) {
            return;
        }
        Long nodeBusinessId = command.getNodeBusinessId();

        // 단일 사업 + Role 목록 기준으로 활성 사용자 ID 조회
        List<Long> userIds = userBusinessQueryUseCase
                .findActiveUserIdsByBusinessIdAndRoles(nodeBusinessId, command.getRecipientRoleCodes());
        List<String> receiverIds = userIds.stream()
                .filter(Objects::nonNull)
                .map(String::valueOf)
                .distinct()
                .toList();
        if (receiverIds.isEmpty()) {
            return;
        }

        String title = "새 공지사항";
        String titleEn = "New notice";
        String writtenAtText = command.getWrittenAt() == null
                ? ""
                : command.getWrittenAt().format(WRITTEN_AT_FORMAT);
        String message = String.format("%s - %s", command.getNoticeTitle() != null ? command.getNoticeTitle() : "", writtenAtText);
        String messageEn = String.format("%s - %s", command.getNoticeTitle() != null ? command.getNoticeTitle() : "", writtenAtText);

        alarmCreateUseCase.createAlarms(AlarmCreateCommand.builder()
                .nodeBusinessId(nodeBusinessId)
                .nodeMeasureId(null)
                .alarmActionCode(ComAlarmActionCode.NOTICE)
                .title(title)
                .titleEn(titleEn)
                .message(message)
                .messageEn(messageEn)
                .receiverIds(receiverIds)
                .build());
    }
}
