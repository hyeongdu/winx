package com.lge.winx.account.access.persistence.port;

import com.lge.winx.account.access.application.dto.UserBusinessContextDto;
import java.util.Optional;

public interface UserBusinessContextQueryPort {
    Optional<UserBusinessContextDto> findContext(Long userId, Long businessId);
}
