package com.lge.winx.account.access.application;

import com.lge.winx.account.access.application.dto.UserBusinessContextDto;
import com.lge.winx.account.access.application.port.UserBusinessContextQueryUseCase;
import com.lge.winx.account.access.persistence.port.UserBusinessContextQueryPort;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserBusinessContextQueryService implements UserBusinessContextQueryUseCase {

    private final UserBusinessContextQueryPort userBusinessContextQueryPort;

    @Override
    public UserBusinessContextDto getContext(Long userId, Long businessId) {
        return userBusinessContextQueryPort.findContext(userId, businessId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.INVALID_REQUEST,
                        "userBusiness not found. userId=" + userId + ", businessId=" + businessId));
    }
}
