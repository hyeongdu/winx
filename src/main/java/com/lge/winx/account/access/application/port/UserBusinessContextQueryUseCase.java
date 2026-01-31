package com.lge.winx.account.access.application.port;

import com.lge.winx.account.access.application.dto.UserBusinessContextDto;

public interface UserBusinessContextQueryUseCase {
    UserBusinessContextDto getContext(Long userId, Long businessId);
}
