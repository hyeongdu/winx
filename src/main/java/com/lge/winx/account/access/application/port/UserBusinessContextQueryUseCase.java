package com.lge.winx.account.access.application.port;

import com.lge.winx.account.access.application.dto.UserBusinessAccessContextDto;

public interface UserBusinessContextQueryUseCase {
    UserBusinessAccessContextDto getContext(Long userId, Long businessId);
}
