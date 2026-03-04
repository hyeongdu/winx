package com.lge.winx.biz.alarm.application;

import com.lge.winx.biz.alarm.application.port.AlarmSingleReadCommandUseCase;
import com.lge.winx.biz.alarm.persistence.entity.Alarm;
import com.lge.winx.biz.alarm.persistence.repository.AlarmJpaRepository;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.time.LocalDateTime;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class AlarmSingleReadCommandService implements AlarmSingleReadCommandUseCase {

    private final AlarmJpaRepository alarmJpaRepository;

    @Override
    public void markAsRead(Long alarmId) {
        String receiverId = resolveCurrentUserId();
        Optional<Alarm> alarmOpt = alarmJpaRepository.findByIdAndReceiverId(alarmId, receiverId);
        if (alarmOpt.isEmpty()) {
            return;
        }

        Alarm alarm = alarmOpt.get();
        if (Boolean.TRUE.equals(alarm.getIsRead())) {
            return;
        }

        LocalDateTime now = AppClock.nowDateTime();
        alarm.setIsRead(true);
        alarm.setReadDtm(now);
        alarmJpaRepository.save(alarm);
    }

    private String resolveCurrentUserId() {
        try {
            String userId = ContextInfoUtil.getContextMemberNoToString();
            if (userId == null || userId.isBlank()) {
                throw new CustomApiException(BaseErrorCode.UNAUTHORIZED, "인증 정보가 없습니다.");
            }
            return userId;
        } catch (RuntimeException e) {
            throw new CustomApiException(BaseErrorCode.UNAUTHORIZED, "인증 정보가 없습니다.");
        }
    }
}
