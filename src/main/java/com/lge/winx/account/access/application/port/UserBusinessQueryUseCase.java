package com.lge.winx.account.access.application.port;

import java.util.List;

public interface UserBusinessQueryUseCase {
    List<Long> getActiveBusinessIdsByUserId(Long userId);
}
