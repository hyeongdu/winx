package com.lge.winx.biz.alarm.application;

import com.lge.winx.biz.alarm.application.port.AlarmAllReadCommandUseCase;
import com.lge.winx.biz.alarm.persistence.repository.AlarmJpaRepository;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class AlarmAllReadCommandService implements AlarmAllReadCommandUseCase {

    private final AlarmJpaRepository alarmJpaRepository;

    @Override
    public void markAllAsRead(Long businessId) {
        String receiverId = resolveCurrentUserId();
        LocalDateTime now = AppClock.nowDateTime();
        alarmJpaRepository.markAllAsReadByReceiverIdAndNodeBusinessId(receiverId, businessId, now);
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
