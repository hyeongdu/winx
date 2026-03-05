package com.lge.winx.biz.alarm.application;

import com.lge.winx.biz.alarm.application.port.AlarmUnreadCountQueryUseCase;
import com.lge.winx.biz.alarm.persistence.repository.AlarmJpaRepository;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AlarmUnreadCountQueryService implements AlarmUnreadCountQueryUseCase {

    private final AlarmJpaRepository alarmJpaRepository;

    @Override
    public long getMyUnreadCount(Long businessId) {
        String receiverId = resolveCurrentUserId();
        return alarmJpaRepository.countByReceiverIdAndNodeBusinessIdAndIsReadFalse(receiverId, businessId);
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
