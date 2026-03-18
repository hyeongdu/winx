package com.lge.winx.biz.alarm.application;

import com.lge.winx.biz.alarm.application.dto.AlarmCreateCommand;
import com.lge.winx.biz.alarm.application.port.AlarmCreateUseCase;
import com.lge.winx.biz.alarm.persistence.dto.AlarmSaveRowCommand;
import com.lge.winx.biz.alarm.persistence.port.AlarmCreatePort;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Slf4j
@RequiredArgsConstructor
@Transactional
public class AlarmCreateService implements AlarmCreateUseCase {

    private static final String SYSTEM_REG_ID = "SYSTEM";

    private final AlarmCreatePort alarmCreatePort;

    @Override
    public void createAlarms(AlarmCreateCommand command) {
        try {
            validate(command);

            LocalDateTime now = AppClock.nowDateTime();
            String regId = resolveRegId(command.getRegId());
            List<String> receiverIds = normalizeReceiverIds(command.getReceiverIds());

            if (receiverIds.isEmpty()) {
                return;
            }

            List<AlarmSaveRowCommand> saveCommands = new ArrayList<>(receiverIds.size());
            for (String receiverId : receiverIds) {
                saveCommands.add(AlarmSaveRowCommand.builder()
                        .nodeBusinessId(command.getNodeBusinessId())
                        .nodeMeasureId(command.getNodeMeasureId())
                        .alarmActionCode(command.getAlarmActionCode().getCode())
                        .receiverId(receiverId)
                        .title(command.getTitle())
                        .titleEn(command.getTitleEn())
                        .message(command.getMessage())
                        .messageEn(command.getMessageEn())
                        .isRead(Boolean.FALSE)
                        .readDtm(null)
                        .regDtm(now)
                        .regId(regId)
                        .build());
            }

            alarmCreatePort.saveAll(saveCommands);
        } catch (Exception e) {
            log.error("Alarm create failed but suppressed. command={}", command, e);
            return;
        }
    }

    private void validate(AlarmCreateCommand command) {
        if (command == null) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "alarm trigger command is required");
        }
        if (command.getNodeBusinessId() == null) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "nodeBusinessId is required");
        }
        if (command.getAlarmActionCode() == null) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "alarmActionCode is required");
        }
        if (command.getTitle() == null || command.getTitle().isBlank()) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "title is required");
        }
        if (command.getMessage() == null || command.getMessage().isBlank()) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "message is required");
        }
        if (command.getReceiverIds() == null || command.getReceiverIds().isEmpty()) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "receiverIds is required");
        }
    }

    private List<String> normalizeReceiverIds(List<String> receiverIds) {
        return receiverIds.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(id -> !id.isBlank())
                .distinct()
                .toList();
    }

    private String resolveRegId(String regId) {
        if (regId != null && !regId.isBlank()) {
            return regId;
        }
        try {
            String contextMemberNo = ContextInfoUtil.getContextMemberNoToString();
            if (contextMemberNo != null && !contextMemberNo.isBlank()) {
                return contextMemberNo;
            }
        } catch (RuntimeException ignored) {
            // no-op
        }
        return SYSTEM_REG_ID;
    }
}
